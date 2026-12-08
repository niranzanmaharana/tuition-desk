package com.tuitiondesk.service;

import com.tuitiondesk.view.EntitlementFeatureView;
import com.tuitiondesk.view.StaffFeatureGrantView;
import com.tuitiondesk.view.UserAccountView;
import com.tuitiondesk.entity.Role;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entity.UserAccount;
import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.repository.TenantRepository;
import com.tuitiondesk.repository.UserAccountRepository;
import com.tuitiondesk.security.TenantContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class UserAccountService {

    /** Org Admin may only create/assign STAFF (never another ORG_ADMIN). */
    private static final Set<Role> ASSIGNABLE_ROLES = EnumSet.of(Role.STAFF);

    private final UserAccountRepository userAccountRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final EntitlementService entitlementService;

    public UserAccountService(
            UserAccountRepository userAccountRepository,
            TenantRepository tenantRepository,
            PasswordEncoder passwordEncoder,
            EntitlementService entitlementService) {
        this.userAccountRepository = userAccountRepository;
        this.tenantRepository = tenantRepository;
        this.passwordEncoder = passwordEncoder;
        this.entitlementService = entitlementService;
    }

    public List<UserAccountView> listUsers() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_USERS, false);
        Long tenantId = TenantContext.requireTenantId();
        return userAccountRepository.findByTenantIdOrderByUsernameAsc(tenantId).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public UserAccountView createUser(UserAccountView request) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_USERS, true);
        Long tenantId = TenantContext.requireTenantId();
        Role role = parseTenantRole(request.getRole());
        String username = request.getUsername().trim();

        if (request.getPassword() == null || request.getPassword().isBlank()) {
            throw new RuntimeException("Password is required");
        }
        if (userAccountRepository.existsByUsernameIgnoreCase(username)) {
            throw new RuntimeException("Username already exists");
        }

        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found"));

        UserAccount user = new UserAccount();
        user.setTenant(tenant);
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName() != null ? request.getFullName().trim() : username);
        user.setRole(role);
        user.setStatus("ACTIVE");
        UserAccount saved = userAccountRepository.save(user);

        if (request.getPermissions() != null) {
            entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_PERMISSIONS, true);
            entitlementService.replaceStaffPermissions(saved.getId(), request.getPermissions());
        }

        return toDtoWithPermissions(saved);
    }

    public UserAccountView updateUser(Long id, UserAccountView request) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_USERS, true);
        Long tenantId = TenantContext.requireTenantId();
        UserAccount user = userAccountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (user.getTenant() == null || !tenantId.equals(user.getTenant().getId())) {
            throw new RuntimeException("User not found");
        }

        boolean self = isCurrentUser(id);
        if (request.getFullName() != null) {
            user.setFullName(request.getFullName().trim());
        }
        if (request.getRole() != null) {
            if (self) {
                throw new RuntimeException("You cannot change your own role");
            }
            user.setRole(parseTenantRole(request.getRole()));
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            if (self) {
                throw new RuntimeException("You cannot change your own status");
            }
            user.setStatus(request.getStatus().trim().toUpperCase());
        }
        UserAccount saved = userAccountRepository.save(user);

        if (request.getPermissions() != null && saved.getRole() == Role.STAFF) {
            entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_PERMISSIONS, true);
            entitlementService.replaceStaffPermissions(saved.getId(), request.getPermissions());
        }

        return toDtoWithPermissions(saved);
    }

    public void resetPassword(Long id, String password) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_USERS, true);
        Long tenantId = TenantContext.requireTenantId();
        UserAccount user = userAccountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (user.getTenant() == null || !tenantId.equals(user.getTenant().getId())) {
            throw new RuntimeException("User not found");
        }
        if (password == null || password.length() < 6) {
            throw new RuntimeException("Password must be at least 6 characters");
        }
        user.setPasswordHash(passwordEncoder.encode(password));
        userAccountRepository.save(user);
    }

    public void deactivateUser(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_USERS, true);
        Long tenantId = TenantContext.requireTenantId();
        UserAccount user = userAccountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (user.getTenant() == null || !tenantId.equals(user.getTenant().getId())) {
            throw new RuntimeException("User not found");
        }
        if (isCurrentUser(id)) {
            throw new RuntimeException("You cannot deactivate your own account");
        }
        user.setStatus("INACTIVE");
        userAccountRepository.save(user);
    }

    @Transactional(readOnly = true)
    public List<StaffFeatureGrantView> getPermissions(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_PERMISSIONS, false);
        return entitlementService.listStaffPermissions(id);
    }

    public List<StaffFeatureGrantView> setPermissions(Long id, List<StaffFeatureGrantView> grants) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_PERMISSIONS, true);
        entitlementService.replaceStaffPermissions(id, grants);
        return entitlementService.listStaffPermissions(id);
    }

    @Transactional(readOnly = true)
    public List<EntitlementFeatureView> listAssignableFeatures() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_PERMISSIONS, false);
        return entitlementService.listAssignableFeaturesForTenant(TenantContext.requireTenantId());
    }

    private boolean isCurrentUser(Long userId) {
        TenantContext.AuthPrincipal principal = TenantContext.get();
        return principal != null && userId != null && userId.equals(principal.userId());
    }

    private Role parseTenantRole(String roleName) {
        if (roleName == null || roleName.isBlank()) {
            return Role.STAFF;
        }
        Role role = Role.valueOf(roleName.trim().toUpperCase());
        if (!ASSIGNABLE_ROLES.contains(role)) {
            throw new RuntimeException("Only STAFF accounts can be created or assigned by Org Admin");
        }
        return role;
    }

    private UserAccountView toDto(UserAccount user) {
        UserAccountView dto = new UserAccountView();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setFullName(user.getFullName());
        dto.setRole(user.getRole().name());
        dto.setStatus(user.getStatus());
        dto.setTenantId(user.getTenant() != null ? user.getTenant().getId() : null);
        dto.setCreatedDate(user.getCreatedAt());
        return dto;
    }

    private UserAccountView toDtoWithPermissions(UserAccount user) {
        UserAccountView dto = toDto(user);
        if (user.getRole() == Role.STAFF) {
            dto.setPermissions(entitlementService.listStaffPermissions(user.getId()));
        }
        return dto;
    }
}
