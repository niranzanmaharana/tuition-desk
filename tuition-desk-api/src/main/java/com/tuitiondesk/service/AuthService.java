package com.tuitiondesk.service;

import com.tuitiondesk.view.AuthResponseView;
import com.tuitiondesk.view.ChangePasswordRequestView;
import com.tuitiondesk.view.LoginRequestView;
import com.tuitiondesk.view.UpdateProfileRequestView;
import com.tuitiondesk.entity.Role;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entity.UserAccount;
import com.tuitiondesk.repository.UserAccountRepository;
import com.tuitiondesk.security.JwtService;
import com.tuitiondesk.security.TenantContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AuthService {

    public static final String PLATFORM_TENANT_CODE = "platform";

    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LogoStorageService logoStorageService;
    private final UserPhotoStorageService userPhotoStorageService;
    private final EntitlementService entitlementService;

    public AuthService(
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            LogoStorageService logoStorageService,
            UserPhotoStorageService userPhotoStorageService,
            EntitlementService entitlementService) {
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.logoStorageService = logoStorageService;
        this.userPhotoStorageService = userPhotoStorageService;
        this.entitlementService = entitlementService;
    }

    @Transactional(readOnly = true)
    public AuthResponseView login(LoginRequestView request) {
        String username = request.getUsername().trim();

        UserAccount user = userAccountRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new RuntimeException("Invalid credentials"));

        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new RuntimeException("User is inactive");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new RuntimeException("Invalid credentials");
        }

        Long tenantId = null;
        String tenantCode = null;
        String tenantName = null;

        boolean hasLogo = false;
        String logoUrl = null;
        if (user.getRole() == Role.PLATFORM_ADMIN) {
            tenantCode = PLATFORM_TENANT_CODE;
            tenantName = "Platform";
        } else {
            Tenant tenant = user.getTenant();
            if (tenant == null) {
                throw new RuntimeException("Invalid credentials");
            }
            if (!"ACTIVE".equalsIgnoreCase(tenant.getStatus())) {
                throw new RuntimeException("Tenant is inactive");
            }
            tenantId = tenant.getId();
            tenantCode = tenant.getCode();
            tenantName = tenant.getName();
            hasLogo = tenant.hasLogo();
            logoUrl = logoStorageService.toPublicUrl(tenant.getLogoPath());
        }

        TenantContext.AuthPrincipal principal = new TenantContext.AuthPrincipal(
                user.getId(),
                user.getUsername(),
                user.getRole(),
                tenantId,
                tenantCode,
                tenantName
        );

        AuthResponseView response = toAuthResponseView(user, tenantId, tenantCode, tenantName, hasLogo, logoUrl);
        response.setToken(jwtService.generateToken(principal));
        return response;
    }

    @Transactional(readOnly = true)
    public AuthResponseView me() {
        TenantContext.AuthPrincipal principal = requirePrincipal();
        UserAccount user = userAccountRepository.findById(principal.userId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        return toAuthResponseViewFromUser(user);
    }

    @Transactional
    public AuthResponseView updateProfile(UpdateProfileRequestView request) {
        TenantContext.AuthPrincipal principal = requirePrincipal();
        UserAccount user = userAccountRepository.findById(principal.userId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        // Staff may only update contact details; Org Admin / Platform Admin may also update name.
        if (user.getRole() != Role.STAFF) {
            String first = request.getFirstName() != null ? request.getFirstName().trim() : "";
            if (first.isBlank()) {
                throw new RuntimeException("First name is required");
            }
            String last = request.getLastName() != null ? request.getLastName().trim() : "";
            user.setFullName(last.isBlank() ? first : first + " " + last);
        }

        if (request.getContactNumber() != null) {
            user.setContactNumber(trimToNull(request.getContactNumber()));
        }
        if (request.getEmail() != null) {
            user.setEmail(trimToNull(request.getEmail()));
        }
        if (request.getAddress() != null) {
            user.setAddress(trimToNull(request.getAddress()));
        }

        userAccountRepository.save(user);
        return toAuthResponseViewFromUser(user);
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @Transactional
    public AuthResponseView uploadPhoto(MultipartFile file) {
        requireOwnPhotoAccess();
        TenantContext.AuthPrincipal principal = requirePrincipal();
        UserAccount user = userAccountRepository.findById(principal.userId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        userPhotoStorageService.storePhoto(user, file);
        userAccountRepository.save(user);
        return toAuthResponseViewFromUser(user);
    }

    @Transactional
    public AuthResponseView clearPhoto() {
        requireOwnPhotoAccess();
        TenantContext.AuthPrincipal principal = requirePrincipal();
        UserAccount user = userAccountRepository.findById(principal.userId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        userPhotoStorageService.clearPhoto(user);
        userAccountRepository.save(user);
        return toAuthResponseViewFromUser(user);
    }

    /** Platform Admin always may manage their own photo; tenant users need FEATURE_OWN_PHOTO. */
    private void requireOwnPhotoAccess() {
        TenantContext.AuthPrincipal principal = TenantContext.get();
        if (principal != null && principal.role() == Role.PLATFORM_ADMIN) {
            return;
        }
        entitlementService.requireFeature(
                com.tuitiondesk.entitlement.FeatureCodes.FEATURE_OWN_PHOTO, true);
    }

    @Transactional
    public void changePassword(ChangePasswordRequestView request) {
        TenantContext.AuthPrincipal principal = requirePrincipal();
        UserAccount user = userAccountRepository.findById(principal.userId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new RuntimeException("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userAccountRepository.save(user);
    }

    private TenantContext.AuthPrincipal requirePrincipal() {
        TenantContext.AuthPrincipal principal = TenantContext.get();
        if (principal == null) {
            throw new RuntimeException("Not authenticated");
        }
        return principal;
    }

    private AuthResponseView toAuthResponseViewFromUser(UserAccount user) {
        Long tenantId = null;
        String tenantCode = null;
        String tenantName = null;
        boolean hasLogo = false;
        String logoUrl = null;

        if (user.getRole() == Role.PLATFORM_ADMIN) {
            tenantCode = PLATFORM_TENANT_CODE;
            tenantName = "Platform";
        } else if (user.getTenant() != null) {
            Tenant tenant = user.getTenant();
            tenantId = tenant.getId();
            tenantCode = tenant.getCode();
            tenantName = tenant.getName();
            hasLogo = tenant.hasLogo();
            logoUrl = logoStorageService.toPublicUrl(tenant.getLogoPath());
        }

        return toAuthResponseView(user, tenantId, tenantCode, tenantName, hasLogo, logoUrl);
    }

    private AuthResponseView toAuthResponseView(
            UserAccount user,
            Long tenantId,
            String tenantCode,
            String tenantName,
            boolean hasLogo,
            String logoUrl) {
        AuthResponseView response = new AuthResponseView();
        response.setUserId(user.getId());
        response.setUsername(user.getUsername());
        response.setFullName(user.getFullName());
        response.setRole(user.getRole().name());
        if (user.getDesignation() != null) {
            response.setDesignationId(user.getDesignation().getId());
            response.setDesignationName(user.getDesignation().getName());
        }
        response.setContactNumber(user.getContactNumber());
        response.setEmail(user.getEmail());
        response.setAddress(user.getAddress());
        response.setTenantId(tenantId);
        response.setTenantCode(tenantCode);
        response.setTenantName(tenantName);
        response.setHasLogo(hasLogo);
        response.setLogoUrl(logoUrl);
        response.setHasPhoto(user.hasPhoto());
        response.setPhotoUrl(userPhotoStorageService.toPublicUrl(user.getPhotoPath()));

        if (user.getRole() != Role.PLATFORM_ADMIN && tenantId != null) {
            var access = entitlementService.resolveFeatureAccessForUser(user);
            response.setFeatureAccess(access);
            response.setEntitledFeatures(new java.util.ArrayList<>(access.keySet()));
            // Profile + password are always available for logged-in tenant users
            ensureAlwaysEntitled(response, com.tuitiondesk.entitlement.FeatureCodes.FEATURE_OWN_PROFILE,
                    com.tuitiondesk.entitlement.FeatureCodes.ACCESS_WRITE);
            ensureAlwaysEntitled(response, com.tuitiondesk.entitlement.FeatureCodes.FEATURE_CHANGE_PASSWORD,
                    com.tuitiondesk.entitlement.FeatureCodes.ACCESS_WRITE);
            // Own salary report for Staff when MODULE_SALARY is entitled (not designation-gated)
            if (user.getRole() == Role.STAFF
                    && entitlementService.isFeatureEnabled(
                            tenantId, com.tuitiondesk.entitlement.FeatureCodes.FEATURE_OWN_SALARY)) {
                ensureAlwaysEntitled(response, com.tuitiondesk.entitlement.FeatureCodes.FEATURE_OWN_SALARY,
                        com.tuitiondesk.entitlement.FeatureCodes.ACCESS_READ);
            }
        }
        return response;
    }

    private void ensureAlwaysEntitled(AuthResponseView response, String featureCode, String access) {
        if (!response.getEntitledFeatures().contains(featureCode)) {
            response.getEntitledFeatures().add(featureCode);
        }
        response.getFeatureAccess().put(featureCode, access);
    }
}
