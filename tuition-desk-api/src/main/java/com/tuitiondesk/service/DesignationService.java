package com.tuitiondesk.service;

import com.tuitiondesk.entity.Designation;
import com.tuitiondesk.entity.DesignationFeature;
import com.tuitiondesk.entity.EntitlementFeature;
import com.tuitiondesk.entity.Role;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entity.UserAccount;
import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.repository.DesignationFeatureRepository;
import com.tuitiondesk.repository.DesignationRepository;
import com.tuitiondesk.repository.EntitlementFeatureRepository;
import com.tuitiondesk.repository.TenantRepository;
import com.tuitiondesk.repository.UserAccountRepository;
import com.tuitiondesk.security.TenantContext;
import com.tuitiondesk.view.DesignationView;
import com.tuitiondesk.view.StaffFeatureGrantView;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class DesignationService {

    private final DesignationRepository designationRepository;
    private final DesignationFeatureRepository designationFeatureRepository;
    private final EntitlementFeatureRepository featureRepository;
    private final TenantRepository tenantRepository;
    private final UserAccountRepository userAccountRepository;
    private final EntitlementService entitlementService;

    public DesignationService(
            DesignationRepository designationRepository,
            DesignationFeatureRepository designationFeatureRepository,
            EntitlementFeatureRepository featureRepository,
            TenantRepository tenantRepository,
            UserAccountRepository userAccountRepository,
            EntitlementService entitlementService) {
        this.designationRepository = designationRepository;
        this.designationFeatureRepository = designationFeatureRepository;
        this.featureRepository = featureRepository;
        this.tenantRepository = tenantRepository;
        this.userAccountRepository = userAccountRepository;
        this.entitlementService = entitlementService;
    }

    @Transactional(readOnly = true)
    public List<DesignationView> list(boolean activeOnly) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_PERMISSIONS, false);
        Long tenantId = TenantContext.requireTenantId();
        List<Designation> rows = activeOnly
                ? designationRepository.findByTenantIdAndStatusOrderByNameAsc(tenantId, "ACTIVE")
                : designationRepository.findByTenantIdOrderByNameAsc(tenantId);
        return rows.stream().map(this::toSummary).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public DesignationView get(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_PERMISSIONS, false);
        Designation designation = requireInTenant(id);
        return toDetail(designation);
    }

    public DesignationView create(DesignationView request) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_PERMISSIONS, true);
        Long tenantId = TenantContext.requireTenantId();
        String name = requireName(request.getName());
        if (designationRepository.existsByTenantIdAndNameIgnoreCase(tenantId, name)) {
            throw new RuntimeException("A designation with this name already exists");
        }

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found"));

        Designation designation = new Designation();
        designation.setTenant(tenant);
        designation.setName(name);
        designation.setDescription(trimToNull(request.getDescription()));
        designation.setStatus(normalizeStatus(request.getStatus()));
        Designation saved = designationRepository.save(designation);

        if (request.getPermissions() != null) {
            replaceTemplatePermissions(saved, request.getPermissions());
        }
        return toDetail(saved);
    }

    public DesignationView update(Long id, DesignationView request) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_PERMISSIONS, true);
        Designation designation = requireInTenant(id);
        Long tenantId = designation.getTenant().getId();

        if (request.getName() != null && !request.getName().isBlank()) {
            String name = requireName(request.getName());
            if (designationRepository.existsByTenantIdAndNameIgnoreCaseAndIdNot(tenantId, name, id)) {
                throw new RuntimeException("A designation with this name already exists");
            }
            designation.setName(name);
        }
        if (request.getDescription() != null) {
            designation.setDescription(trimToNull(request.getDescription()));
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            designation.setStatus(normalizeStatus(request.getStatus()));
        }
        Designation saved = designationRepository.save(designation);

        if (request.getPermissions() != null) {
            replaceTemplatePermissions(saved, request.getPermissions());
            syncStaffOnDesignation(saved);
        }
        return toDetail(saved);
    }

    public void deactivate(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_PERMISSIONS, true);
        Designation designation = requireInTenant(id);
        long staffCount = userAccountRepository.countByDesignationId(id);
        if (staffCount > 0) {
            throw new RuntimeException(
                    "Cannot deactivate a designation that is assigned to staff. Reassign staff first.");
        }
        designation.setStatus("INACTIVE");
        designationRepository.save(designation);
    }

    /** Assign designation to a STAFF user and materialize staff_feature grants. */
    public void assignToStaff(UserAccount user, Long designationId) {
        if (user.getRole() != Role.STAFF) {
            throw new RuntimeException("Only STAFF accounts use designations");
        }
        Designation designation = requireInTenant(designationId);
        if (!"ACTIVE".equalsIgnoreCase(designation.getStatus())) {
            throw new RuntimeException("Designation is not active");
        }
        user.setDesignation(designation);
        entitlementService.replaceStaffPermissions(user.getId(), listGrantViews(designation.getId()));
    }

    @Transactional(readOnly = true)
    public Designation requireInTenant(Long id) {
        Long tenantId = TenantContext.requireTenantId();
        return designationRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new RuntimeException("Designation not found"));
    }

    private void replaceTemplatePermissions(Designation designation, List<StaffFeatureGrantView> grants) {
        Long tenantId = designation.getTenant().getId();
        designationFeatureRepository.deleteByDesignationId(designation.getId());
        designationFeatureRepository.flush();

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
            if (!entitlementService.isFeatureEnabled(tenantId, feature.getCode())) {
                throw new RuntimeException(feature.getName() + " is not entitled for this organization");
            }
            String access = grant.getAccess().trim().toUpperCase();
            if (!FeatureCodes.ACCESS_READ.equals(access) && !FeatureCodes.ACCESS_WRITE.equals(access)) {
                throw new RuntimeException("Access must be READ or WRITE");
            }
            if (FeatureCodes.ACCESS_WRITE.equals(access) && !feature.isSupportsWrite()) {
                throw new RuntimeException(feature.getName() + " does not support WRITE");
            }

            DesignationFeature row = new DesignationFeature();
            row.setTenant(designation.getTenant());
            row.setDesignation(designation);
            row.setFeature(feature);
            row.setAccess(access);
            designationFeatureRepository.save(row);
        }
    }

    private void syncStaffOnDesignation(Designation designation) {
        List<StaffFeatureGrantView> grants = listGrantViews(designation.getId());
        for (UserAccount user : userAccountRepository.findByDesignationIdOrderByUsernameAsc(designation.getId())) {
            if (user.getRole() == Role.STAFF) {
                entitlementService.replaceStaffPermissions(user.getId(), grants);
            }
        }
    }

    private List<StaffFeatureGrantView> listGrantViews(Long designationId) {
        Map<Long, EntitlementFeature> byId = featureRepository.findAll().stream()
                .collect(Collectors.toMap(EntitlementFeature::getId, f -> f));
        List<StaffFeatureGrantView> result = new ArrayList<>();
        for (DesignationFeature grant : designationFeatureRepository.findByDesignationId(designationId)) {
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

    private DesignationView toSummary(Designation designation) {
        DesignationView view = new DesignationView();
        view.setId(designation.getId());
        view.setName(designation.getName());
        view.setDescription(designation.getDescription());
        view.setStatus(designation.getStatus());
        view.setStaffCount((int) userAccountRepository.countByDesignationId(designation.getId()));
        return view;
    }

    private DesignationView toDetail(Designation designation) {
        DesignationView view = toSummary(designation);
        view.setPermissions(listGrantViews(designation.getId()));
        return view;
    }

    private static String requireName(String name) {
        if (name == null || name.isBlank()) {
            throw new RuntimeException("Designation name is required");
        }
        return name.trim();
    }

    private static String normalizeStatus(String status) {
        if (status == null || status.isBlank()) {
            return "ACTIVE";
        }
        String normalized = status.trim().toUpperCase();
        if (!"ACTIVE".equals(normalized) && !"INACTIVE".equals(normalized)) {
            throw new RuntimeException("Status must be ACTIVE or INACTIVE");
        }
        return normalized;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
