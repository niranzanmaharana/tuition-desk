package com.tuitiondesk.service;

import com.tuitiondesk.view.AuthResponseView;
import com.tuitiondesk.view.OrgSettingsResponseView;
import com.tuitiondesk.view.UpdateOrgSettingsRequestView;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entity.UserAccount;
import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.repository.TenantRepository;
import com.tuitiondesk.repository.UserAccountRepository;
import com.tuitiondesk.security.JwtService;
import com.tuitiondesk.security.TenantContext;
import com.tuitiondesk.util.TenantLogoSupport;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class OrgSettingsService {

    private final TenantRepository tenantRepository;
    private final UserAccountRepository userAccountRepository;
    private final JwtService jwtService;
    private final LogoStorageService logoStorageService;
    private final EntitlementService entitlementService;

    public OrgSettingsService(
            TenantRepository tenantRepository,
            UserAccountRepository userAccountRepository,
            JwtService jwtService,
            LogoStorageService logoStorageService,
            EntitlementService entitlementService) {
        this.tenantRepository = tenantRepository;
        this.userAccountRepository = userAccountRepository;
        this.jwtService = jwtService;
        this.logoStorageService = logoStorageService;
        this.entitlementService = entitlementService;
    }

    @Transactional(readOnly = true)
    public OrgSettingsResponseView getSettings() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_INSTITUTE_PROFILE, false);
        return toDto(requireTenant(), logoStorageService);
    }

    @Transactional
    public AuthResponseView updateSettings(UpdateOrgSettingsRequestView request) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_INSTITUTE_PROFILE, true);
        Tenant tenant = requireTenant();
        applyDetails(tenant, request);
        tenantRepository.save(tenant);
        return refreshAuth(tenant);
    }

    @Transactional
    public AuthResponseView uploadLogo(MultipartFile file) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_INSTITUTE_LOGO, true);
        Tenant tenant = requireTenant();
        logoStorageService.storeLogo(tenant, file);
        tenantRepository.save(tenant);
        return refreshAuth(tenant);
    }

    @Transactional
    public AuthResponseView clearLogo() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_INSTITUTE_LOGO, true);
        Tenant tenant = requireTenant();
        logoStorageService.clearLogo(tenant);
        tenantRepository.save(tenant);
        return refreshAuth(tenant);
    }

    @Transactional(readOnly = true)
    public LogoPayload getLogo() {
        entitlementService.requireAnyFeature(false,
                FeatureCodes.FEATURE_INSTITUTE_LOGO,
                FeatureCodes.FEATURE_INSTITUTE_PROFILE);
        Tenant tenant = requireTenant();
        return new LogoPayload(
                logoStorageService.readLogoBytes(tenant),
                logoStorageService.contentTypeFor(tenant));
    }

    public static void applyDetails(Tenant tenant, UpdateOrgSettingsRequestView request) {
        String name = request.getName() != null ? request.getName().trim() : "";
        if (name.isBlank()) {
            throw new RuntimeException("Institute name is required");
        }
        tenant.setName(name);
        tenant.setAddress(TenantLogoSupport.blankToNull(request.getAddress()));
        tenant.setCity(TenantLogoSupport.blankToNull(request.getCity()));
        tenant.setEmail(TenantLogoSupport.blankToNull(request.getEmail()));
        tenant.setContactNumber(TenantLogoSupport.blankToNull(request.getContactNumber()));
        tenant.setWebsite(TenantLogoSupport.blankToNull(request.getWebsite()));
    }

    public static OrgSettingsResponseView toDto(Tenant tenant, LogoStorageService logoStorageService) {
        OrgSettingsResponseView dto = new OrgSettingsResponseView();
        dto.setTenantId(tenant.getId());
        dto.setName(tenant.getName());
        dto.setCode(tenant.getCode());
        dto.setAddress(tenant.getAddress());
        dto.setCity(tenant.getCity());
        dto.setEmail(tenant.getEmail());
        dto.setContactNumber(tenant.getContactNumber());
        dto.setWebsite(tenant.getWebsite());
        dto.setHasLogo(tenant.hasLogo());
        dto.setLogoUrl(logoStorageService.toPublicUrl(tenant.getLogoPath()));
        return dto;
    }

    private AuthResponseView refreshAuth(Tenant tenant) {
        TenantContext.AuthPrincipal principal = TenantContext.get();
        if (principal == null) {
            throw new RuntimeException("Not authenticated");
        }
        UserAccount user = userAccountRepository.findById(principal.userId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        TenantContext.AuthPrincipal refreshed = new TenantContext.AuthPrincipal(
                user.getId(),
                user.getUsername(),
                user.getRole(),
                tenant.getId(),
                tenant.getCode(),
                tenant.getName()
        );

        AuthResponseView response = new AuthResponseView();
        response.setUserId(user.getId());
        response.setUsername(user.getUsername());
        response.setFullName(user.getFullName());
        response.setRole(user.getRole().name());
        response.setTenantId(tenant.getId());
        response.setTenantCode(tenant.getCode());
        response.setTenantName(tenant.getName());
        response.setHasLogo(tenant.hasLogo());
        response.setLogoUrl(logoStorageService.toPublicUrl(tenant.getLogoPath()));
        response.setHasPhoto(user.hasPhoto());
        var access = entitlementService.resolveFeatureAccessForUser(user);
        response.setFeatureAccess(access);
        response.setEntitledFeatures(new java.util.ArrayList<>(access.keySet()));
        response.setToken(jwtService.generateToken(refreshed));
        return response;
    }

    private Tenant requireTenant() {
        Long tenantId = TenantContext.requireTenantId();
        return tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Institute not found"));
    }

    public record LogoPayload(byte[] bytes, String contentType) {
    }
}
