package com.tuitiondesk.service;

import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.entity.EntitlementFeature;
import com.tuitiondesk.entity.EntitlementModule;
import com.tuitiondesk.entity.Role;
import com.tuitiondesk.entity.StaffFeature;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entity.TenantFeature;
import com.tuitiondesk.entity.TenantModule;
import com.tuitiondesk.entity.UserAccount;
import com.tuitiondesk.repository.EntitlementFeatureRepository;
import com.tuitiondesk.repository.EntitlementModuleRepository;
import com.tuitiondesk.repository.StaffFeatureRepository;
import com.tuitiondesk.repository.TenantFeatureRepository;
import com.tuitiondesk.repository.TenantModuleRepository;
import com.tuitiondesk.repository.TenantRepository;
import com.tuitiondesk.repository.UserAccountRepository;
import com.tuitiondesk.security.TenantContext;
import com.tuitiondesk.view.EntitlementFeatureView;
import com.tuitiondesk.view.EntitlementModuleView;
import com.tuitiondesk.view.StaffFeatureGrantView;
import com.tuitiondesk.view.TenantEntitlementsView;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class EntitlementService {

    private final EntitlementModuleRepository moduleRepository;
    private final EntitlementFeatureRepository featureRepository;
    private final TenantModuleRepository tenantModuleRepository;
    private final TenantFeatureRepository tenantFeatureRepository;
    private final StaffFeatureRepository staffFeatureRepository;
    private final TenantRepository tenantRepository;
    private final UserAccountRepository userAccountRepository;

    public EntitlementService(
            EntitlementModuleRepository moduleRepository,
            EntitlementFeatureRepository featureRepository,
            TenantModuleRepository tenantModuleRepository,
            TenantFeatureRepository tenantFeatureRepository,
            StaffFeatureRepository staffFeatureRepository,
            TenantRepository tenantRepository,
            UserAccountRepository userAccountRepository) {
        this.moduleRepository = moduleRepository;
        this.featureRepository = featureRepository;
        this.tenantModuleRepository = tenantModuleRepository;
        this.tenantFeatureRepository = tenantFeatureRepository;
        this.staffFeatureRepository = staffFeatureRepository;
        this.tenantRepository = tenantRepository;
        this.userAccountRepository = userAccountRepository;
    }

    /**
     * Grant Core packaging defaults: always-on modules plus Core modules with defaultEnabled.
     * Advanced modules stay off until Platform Admin enables them.
     */
    public void grantCoreToTenant(Tenant tenant) {
        Long granterId = currentUserId();
        for (EntitlementModule module : moduleRepository.findAllByOrderBySortOrderAsc()) {
            if (!Boolean.TRUE.equals(module.getActive())) {
                continue;
            }
            boolean grant = module.isAlwaysOn()
                    || (FeatureCodes.KIND_CORE.equalsIgnoreCase(module.getKind()) && module.isDefaultEnabled());
            if (!grant) {
                continue;
            }
            enableModuleWithDefaultFeatures(tenant, module, granterId);
        }
    }

    /** Ensure every tenant has Core defaults; also force always-on / new default Core modules. */
    public void ensureCoreForAllTenants() {
        for (Tenant tenant : tenantRepository.findAll()) {
            if (tenantModuleRepository.findByTenantId(tenant.getId()).isEmpty()) {
                grantCoreToTenant(tenant);
            } else {
                ensureAlwaysOnModules(tenant);
                ensureMissingDefaultCoreModules(tenant);
            }
        }
    }

    /** Force always-on catalog modules enabled for a tenant. */
    public void ensureAlwaysOnModules(Tenant tenant) {
        Long granterId = currentUserId();
        for (EntitlementModule module : moduleRepository.findAllByOrderBySortOrderAsc()) {
            if (!Boolean.TRUE.equals(module.getActive()) || !module.isAlwaysOn()) {
                continue;
            }
            enableModuleWithDefaultFeatures(tenant, module, granterId);
        }
    }

    /**
     * Grant newly added Core modules that are default-enabled when the tenant has no row yet.
     * Does not re-enable a module Platform Admin previously turned off.
     */
    public void ensureMissingDefaultCoreModules(Tenant tenant) {
        Long granterId = currentUserId();
        for (EntitlementModule module : moduleRepository.findAllByOrderBySortOrderAsc()) {
            if (!Boolean.TRUE.equals(module.getActive())) {
                continue;
            }
            if (module.isAlwaysOn()) {
                continue;
            }
            if (!FeatureCodes.KIND_CORE.equalsIgnoreCase(module.getKind()) || !module.isDefaultEnabled()) {
                continue;
            }
            boolean alreadyConfigured = tenantModuleRepository
                    .findByTenantIdAndModuleId(tenant.getId(), module.getId())
                    .isPresent();
            if (alreadyConfigured) {
                continue;
            }
            enableModuleWithDefaultFeatures(tenant, module, granterId);
        }
    }

    /**
     * Enable a module and entitle every active feature under it.
     * Platform Admin only toggles modules; Org Admin assigns features to Staff.
     */
    private void enableModuleWithDefaultFeatures(Tenant tenant, EntitlementModule module, Long granterId) {
        TenantModule tm = tenantModuleRepository
                .findByTenantIdAndModuleId(tenant.getId(), module.getId())
                .orElseGet(TenantModule::new);
        tm.setTenant(tenant);
        tm.setModule(module);
        tm.setEnabled(true);
        tm.setGrantedByUserId(granterId);
        tenantModuleRepository.save(tm);
        syncFeaturesToModuleState(tenant, module, true, granterId);
    }

    /** Mirror module on/off onto all active features (no per-feature Platform Admin control). */
    private void syncFeaturesToModuleState(
            Tenant tenant, EntitlementModule module, boolean moduleEnabled, Long granterId) {
        for (EntitlementFeature feature : featureRepository.findByModuleIdOrderBySortOrderAsc(module.getId())) {
            if (!Boolean.TRUE.equals(feature.getActive())) {
                continue;
            }
            TenantFeature tf = tenantFeatureRepository
                    .findByTenantIdAndFeatureId(tenant.getId(), feature.getId())
                    .orElseGet(TenantFeature::new);
            tf.setTenant(tenant);
            tf.setFeature(feature);
            tf.setEnabled(moduleEnabled || feature.isAlwaysOn());
            tf.setGrantedByUserId(granterId);
            tenantFeatureRepository.save(tf);
        }
    }

    @Transactional(readOnly = true)
    public boolean isFeatureEnabled(Long tenantId, String featureCode) {
        if (tenantId == null || featureCode == null || featureCode.isBlank()) {
            return false;
        }
        EntitlementFeature feature = featureRepository.findByCode(featureCode.trim()).orElse(null);
        if (feature == null || !Boolean.TRUE.equals(feature.getActive())) {
            return false;
        }
        EntitlementModule module = feature.getModule();
        if (module == null || !Boolean.TRUE.equals(module.getActive())) {
            return false;
        }
        // Module-level packaging only: all active features are entitled when the module is on.
        if (module.isAlwaysOn() || feature.isAlwaysOn()) {
            return true;
        }
        Optional<TenantModule> tm = tenantModuleRepository.findByTenantIdAndModuleId(tenantId, module.getId());
        return tm.isPresent() && tm.get().isEnabled();
    }

    @Transactional(readOnly = true)
    public boolean hasStaffAccess(Long userId, String featureCode, boolean writeRequired) {
        if (userId == null || featureCode == null) {
            return false;
        }
        EntitlementFeature feature = featureRepository.findByCode(featureCode.trim()).orElse(null);
        if (feature == null) {
            return false;
        }
        Optional<StaffFeature> grant = staffFeatureRepository.findByUserIdAndFeatureId(userId, feature.getId());
        if (grant.isEmpty()) {
            return false;
        }
        String access = grant.get().getAccess();
        if (writeRequired) {
            return FeatureCodes.ACCESS_WRITE.equalsIgnoreCase(access);
        }
        return FeatureCodes.ACCESS_READ.equalsIgnoreCase(access)
                || FeatureCodes.ACCESS_WRITE.equalsIgnoreCase(access);
    }

    /**
     * Enforce feature access for the current principal.
     * PLATFORM_ADMIN is denied on tenant business features.
     */
    @Transactional(readOnly = true)
    public void requireFeature(String featureCode, boolean writeRequired) {
        TenantContext.AuthPrincipal principal = TenantContext.get();
        if (principal == null) {
            throw new AccessDeniedException("Not authenticated");
        }
        if (principal.role() == Role.PLATFORM_ADMIN) {
            throw new AccessDeniedException("Platform admin cannot access tenant business features");
        }
        Long tenantId = principal.tenantId();
        String label = featureLabel(featureCode);
        if (tenantId == null || !isFeatureEnabled(tenantId, featureCode)) {
            throw new AccessDeniedException(label + " is not entitled for this organization");
        }
        if (principal.role() == Role.ORG_ADMIN) {
            return;
        }
        if (principal.role() == Role.STAFF) {
            if (!hasStaffAccess(principal.userId(), featureCode, writeRequired)) {
                throw new AccessDeniedException("Insufficient permission for " + label);
            }
            return;
        }
        throw new AccessDeniedException("Access denied");
    }

    /** Succeeds if the user has access to any of the given features. */
    @Transactional(readOnly = true)
    public void requireAnyFeature(boolean writeRequired, String... featureCodes) {
        AccessDeniedException last = null;
        for (String code : featureCodes) {
            try {
                requireFeature(code, writeRequired);
                return;
            } catch (AccessDeniedException ex) {
                last = ex;
            }
        }
        throw last != null ? last : new AccessDeniedException("Access denied");
    }

    @Transactional(readOnly = true)
    public List<EntitlementModuleView> getCatalog() {
        return buildModuleViews(null, false);
    }

    @Transactional(readOnly = true)
    public TenantEntitlementsView getTenantEntitlements(Long tenantId) {
        requireTenant(tenantId);
        TenantEntitlementsView view = new TenantEntitlementsView();
        view.setTenantId(tenantId);
        view.setModules(buildModuleViews(tenantId, true));
        return view;
    }

    /**
     * Platform Admin updates module packages only. Sub-features are not accepted;
     * enabling a module entitles all of its active features for Org Admin / Staff grants.
     */
    public TenantEntitlementsView updateTenantEntitlements(Long tenantId, TenantEntitlementsView request) {
        Tenant tenant = requireTenant(tenantId);
        Long granterId = currentUserId();
        if (request.getModules() == null) {
            return getTenantEntitlements(tenantId);
        }

        Map<String, EntitlementModule> modulesByCode = moduleRepository.findAll().stream()
                .collect(Collectors.toMap(EntitlementModule::getCode, m -> m, (a, b) -> a));

        for (EntitlementModuleView moduleView : request.getModules()) {
            if (moduleView.getCode() == null) {
                continue;
            }
            EntitlementModule module = modulesByCode.get(moduleView.getCode());
            if (module == null) {
                throw new RuntimeException("Unknown module: " + moduleView.getCode());
            }
            TenantModule tm = tenantModuleRepository
                    .findByTenantIdAndModuleId(tenantId, module.getId())
                    .orElseGet(TenantModule::new);
            tm.setTenant(tenant);
            tm.setModule(module);
            if (module.isAlwaysOn()) {
                tm.setEnabled(true);
            } else if (moduleView.getEnabled() != null) {
                tm.setEnabled(Boolean.TRUE.equals(moduleView.getEnabled()));
            } else if (tm.getId() == null) {
                tm.setEnabled(false);
            }
            if (moduleView.getSeatLimit() != null) {
                tm.setSeatLimit(moduleView.getSeatLimit());
            }
            tm.setGrantedByUserId(granterId);
            tenantModuleRepository.save(tm);
            syncFeaturesToModuleState(tenant, module, tm.isEnabled(), granterId);
        }

        validateTenantDependencies(tenantId);
        return getTenantEntitlements(tenantId);
    }

    @Transactional(readOnly = true)
    public List<String> resolveEntitledFeatureCodes(Long tenantId) {
        List<String> codes = new ArrayList<>();
        for (EntitlementFeature feature : featureRepository.findAllByOrderBySortOrderAsc()) {
            if (isFeatureEnabled(tenantId, feature.getCode())) {
                codes.add(feature.getCode());
            }
        }
        return codes;
    }

    @Transactional(readOnly = true)
    public Map<String, String> resolveFeatureAccessForUser(UserAccount user) {
        Map<String, String> access = new LinkedHashMap<>();
        if (user.getRole() == Role.PLATFORM_ADMIN || user.getTenant() == null) {
            return access;
        }
        Long tenantId = user.getTenant().getId();
        List<String> entitled = resolveEntitledFeatureCodes(tenantId);
        if (user.getRole() == Role.ORG_ADMIN) {
            for (String code : entitled) {
                access.put(code, FeatureCodes.ACCESS_WRITE);
            }
            return access;
        }
        if (user.getRole() == Role.STAFF) {
            Map<Long, EntitlementFeature> byId = featureRepository.findAll().stream()
                    .collect(Collectors.toMap(EntitlementFeature::getId, f -> f));
            for (StaffFeature grant : staffFeatureRepository.findByTenantIdAndUserId(tenantId, user.getId())) {
                EntitlementFeature feature = byId.get(grant.getFeature().getId());
                if (feature == null) {
                    continue;
                }
                if (!entitled.contains(feature.getCode())) {
                    continue;
                }
                access.put(feature.getCode(), grant.getAccess());
            }
        }
        return access;
    }

    @Transactional(readOnly = true)
    public List<StaffFeatureGrantView> listStaffPermissions(Long userId) {
        UserAccount user = requireStaffInTenant(userId);
        Map<Long, EntitlementFeature> byId = featureRepository.findAll().stream()
                .collect(Collectors.toMap(EntitlementFeature::getId, f -> f));
        List<StaffFeatureGrantView> result = new ArrayList<>();
        for (StaffFeature grant : staffFeatureRepository.findByTenantIdAndUserId(
                user.getTenant().getId(), user.getId())) {
            EntitlementFeature feature = byId.get(grant.getFeature().getId());
            if (feature == null) {
                continue;
            }
            StaffFeatureGrantView view = new StaffFeatureGrantView();
            view.setFeatureCode(feature.getCode());
            view.setAccess(grant.getAccess());
            result.add(view);
        }
        return result;
    }

    public void replaceStaffPermissions(Long userId, List<StaffFeatureGrantView> grants) {
        UserAccount user = requireStaffInTenant(userId);
        Long tenantId = user.getTenant().getId();
        Long granterId = currentUserId();

        staffFeatureRepository.deleteByUserId(userId);
        staffFeatureRepository.flush();

        if (grants == null || grants.isEmpty()) {
            return;
        }

        Map<String, EntitlementFeature> byCode = featureRepository.findAll().stream()
                .collect(Collectors.toMap(EntitlementFeature::getCode, f -> f, (a, b) -> a));

        for (StaffFeatureGrantView grant : grants) {
            if (grant.getFeatureCode() == null || grant.getAccess() == null) {
                continue;
            }
            EntitlementFeature feature = byCode.get(grant.getFeatureCode().trim());
            if (feature == null) {
                throw new RuntimeException("Unknown feature: " + grant.getFeatureCode());
            }
            if (!feature.isAssignableToStaff()) {
                throw new RuntimeException(feature.getName() + " is not assignable to staff");
            }
            if (!isFeatureEnabled(tenantId, feature.getCode())) {
                throw new RuntimeException(feature.getName() + " is not entitled for this organization");
            }
            String access = grant.getAccess().trim().toUpperCase();
            if (!FeatureCodes.ACCESS_READ.equals(access) && !FeatureCodes.ACCESS_WRITE.equals(access)) {
                throw new RuntimeException("Access must be READ or WRITE");
            }
            if (FeatureCodes.ACCESS_WRITE.equals(access) && !feature.isSupportsWrite()) {
                throw new RuntimeException(feature.getName() + " does not support WRITE");
            }

            StaffFeature row = new StaffFeature();
            row.setTenant(user.getTenant());
            row.setUser(user);
            row.setFeature(feature);
            row.setAccess(access);
            row.setGrantedByUserId(granterId);
            staffFeatureRepository.save(row);
        }
    }

    @Transactional(readOnly = true)
    public List<EntitlementFeatureView> listAssignableFeaturesForTenant(Long tenantId) {
        List<EntitlementFeatureView> result = new ArrayList<>();
        for (EntitlementFeature feature : featureRepository.findAllByOrderBySortOrderAsc()) {
            if (!feature.isAssignableToStaff()) {
                continue;
            }
            if (!isFeatureEnabled(tenantId, feature.getCode())) {
                continue;
            }
            result.add(toFeatureView(feature, true));
        }
        return result;
    }

    private void validateTenantDependencies(Long tenantId) {
        if (moduleEnabled(tenantId, FeatureCodes.MODULE_STUDENT)
                && !moduleEnabled(tenantId, FeatureCodes.MODULE_ACADEMIC)) {
            throw new RuntimeException("Student module requires Academic module");
        }
        if (moduleEnabled(tenantId, FeatureCodes.MODULE_TEACHER)
                && !moduleEnabled(tenantId, FeatureCodes.MODULE_ACADEMIC)) {
            throw new RuntimeException("Teacher module requires Academic module");
        }
    }

    private boolean moduleEnabled(Long tenantId, String moduleCode) {
        EntitlementModule module = moduleRepository.findByCode(moduleCode).orElse(null);
        if (module == null || !Boolean.TRUE.equals(module.getActive())) {
            return false;
        }
        if (module.isAlwaysOn()) {
            return true;
        }
        return tenantModuleRepository.findByTenantIdAndModule_Code(tenantId, moduleCode)
                .map(TenantModule::isEnabled)
                .orElse(false);
    }

    private List<EntitlementModuleView> buildModuleViews(Long tenantId, boolean includeTenantState) {
        Map<Long, TenantModule> tenantModules = new HashMap<>();
        if (tenantId != null) {
            for (TenantModule tm : tenantModuleRepository.findByTenantId(tenantId)) {
                tenantModules.put(tm.getModule().getId(), tm);
            }
        }

        List<EntitlementModuleView> modules = new ArrayList<>();
        for (EntitlementModule module : moduleRepository.findAllByOrderBySortOrderAsc()) {
            if (!Boolean.TRUE.equals(module.getActive()) && !includeTenantState) {
                continue;
            }
            if (!module.isPlatformConfigurable()) {
                continue;
            }
            EntitlementModuleView mv = new EntitlementModuleView();
            mv.setId(module.getId());
            mv.setCode(module.getCode());
            mv.setName(module.getName());
            mv.setDescription(module.getDescription());
            mv.setKind(normalizeKind(module.getKind()));
            mv.setSortOrder(module.getSortOrder());
            mv.setActive(Boolean.TRUE.equals(module.getActive()));
            mv.setAlwaysOn(module.isAlwaysOn());
            mv.setDefaultEnabled(module.isDefaultEnabled());
            mv.setPlatformConfigurable(module.isPlatformConfigurable());

            TenantModule tm = tenantModules.get(module.getId());
            if (includeTenantState) {
                boolean enabled = module.isAlwaysOn() || (tm != null && tm.isEnabled());
                mv.setEnabled(enabled);
                mv.setSeatLimit(tm != null ? tm.getSeatLimit() : null);
            }

            // Platform Admin configures modules only; feature lists are for Org Admin staff grants.
            mv.setFeatures(List.of());
            modules.add(mv);
        }
        return modules;
    }

    private String normalizeKind(String kind) {
        if (kind != null && "ADDON".equalsIgnoreCase(kind)) {
            return FeatureCodes.KIND_ADVANCED;
        }
        return kind;
    }

    private EntitlementFeatureView toFeatureView(EntitlementFeature feature, Boolean enabled) {
        EntitlementFeatureView fv = new EntitlementFeatureView();
        fv.setId(feature.getId());
        fv.setCode(feature.getCode());
        fv.setName(feature.getName());
        fv.setDescription(feature.getDescription());
        fv.setDefaultEnabled(feature.isDefaultEnabled());
        fv.setAssignableToStaff(feature.isAssignableToStaff());
        fv.setSupportsRead(feature.isSupportsRead());
        fv.setSupportsWrite(feature.isSupportsWrite());
        fv.setDependsOnFeatureCode(feature.getDependsOnFeatureCode());
        fv.setSortOrder(feature.getSortOrder());
        fv.setActive(Boolean.TRUE.equals(feature.getActive()));
        fv.setAlwaysOn(feature.isAlwaysOn());
        fv.setPlatformConfigurable(feature.isPlatformConfigurable());
        fv.setEnabled(enabled);
        return fv;
    }

    private UserAccount requireStaffInTenant(Long userId) {
        Long tenantId = TenantContext.requireTenantId();
        UserAccount user = userAccountRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (user.getTenant() == null || !tenantId.equals(user.getTenant().getId())) {
            throw new RuntimeException("User not found");
        }
        if (user.getRole() != Role.STAFF) {
            throw new RuntimeException("Permissions can only be assigned to STAFF users");
        }
        return user;
    }

    private Tenant requireTenant(Long tenantId) {
        return tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found"));
    }

    private Long currentUserId() {
        TenantContext.AuthPrincipal principal = TenantContext.get();
        return principal != null ? principal.userId() : null;
    }

    private String featureLabel(String featureCode) {
        if (featureCode == null || featureCode.isBlank()) {
            return "Feature";
        }
        return featureRepository.findByCode(featureCode.trim())
                .map(EntitlementFeature::getName)
                .filter(name -> name != null && !name.isBlank())
                .orElse(featureCode.trim());
    }
}
