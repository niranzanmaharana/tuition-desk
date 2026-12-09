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

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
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
    private final DesignationService designationService;
    private final InstituteCodeService instituteCodeService;

    public UserAccountService(
            UserAccountRepository userAccountRepository,
            TenantRepository tenantRepository,
            PasswordEncoder passwordEncoder,
            EntitlementService entitlementService,
            DesignationService designationService,
            InstituteCodeService instituteCodeService) {
        this.userAccountRepository = userAccountRepository;
        this.tenantRepository = tenantRepository;
        this.passwordEncoder = passwordEncoder;
        this.entitlementService = entitlementService;
        this.designationService = designationService;
        this.instituteCodeService = instituteCodeService;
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
        requireUniqueUsername(username);
        if (request.getDesignationId() == null) {
            throw new RuntimeException("Designation is required");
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
        user.setStaffCode(instituteCodeService.nextStaffCode(tenant));
        applyProfileFields(user, request, true);
        UserAccount saved = userAccountRepository.save(user);

        designationService.assignToStaff(saved, request.getDesignationId());
        saved = userAccountRepository.save(saved);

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

        if (request.getUsername() != null && !request.getUsername().isBlank()
                && !request.getUsername().trim().equalsIgnoreCase(user.getUsername())) {
            throw new RuntimeException("Username cannot be changed once the account is created");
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
        applyProfileFields(user, request, false);

        boolean designationChanged = false;
        if (request.getDesignationId() != null && user.getRole() == Role.STAFF) {
            Long currentId = user.getDesignation() != null ? user.getDesignation().getId() : null;
            if (!request.getDesignationId().equals(currentId)) {
                designationService.assignToStaff(user, request.getDesignationId());
                designationChanged = true;
            }
        }

        UserAccount saved = userAccountRepository.save(user);
        if (!designationChanged && request.getPermissions() != null && saved.getRole() == Role.STAFF) {
            // Free-form permission edits are no longer supported; ignore or reject.
            throw new RuntimeException("Staff permissions are managed through designations");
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
        throw new RuntimeException("Staff permissions are managed through designations");
    }

    public UserAccountView changeDesignation(Long id, Long designationId) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_USERS, true);
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_PERMISSIONS, true);
        Long tenantId = TenantContext.requireTenantId();
        UserAccount user = userAccountRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (user.getTenant() == null || !tenantId.equals(user.getTenant().getId())) {
            throw new RuntimeException("User not found");
        }
        if (user.getRole() != Role.STAFF) {
            throw new RuntimeException("Only STAFF accounts use designations");
        }
        if (designationId == null) {
            throw new RuntimeException("Designation is required");
        }
        designationService.assignToStaff(user, designationId);
        UserAccount saved = userAccountRepository.save(user);
        return toDtoWithPermissions(saved);
    }

    @Transactional(readOnly = true)
    public List<EntitlementFeatureView> listAssignableFeatures() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STAFF_PERMISSIONS, false);
        return entitlementService.listAssignableFeaturesForTenant(TenantContext.requireTenantId());
    }

    /** Active STAFF with monthlySalary &gt; 0 for salary recording. */
    @Transactional(readOnly = true)
    public List<UserAccountView> listPayableStaff() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SALARY_RECORD, false);
        Long tenantId = TenantContext.requireTenantId();
        return userAccountRepository
                .findByTenantIdAndRoleAndStatusOrderByFullNameAscUsernameAsc(tenantId, Role.STAFF, "ACTIVE")
                .stream()
                .filter(u -> u.getMonthlySalary() != null && u.getMonthlySalary().compareTo(BigDecimal.ZERO) > 0)
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    private void requireUniqueUsername(String username) {
        if (userAccountRepository.existsByUsernameIgnoreCase(username)) {
            throw new RuntimeException(
                    "Username '" + username + "' is already taken. Choose a different username.");
        }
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

    private void applyProfileFields(UserAccount user, UserAccountView request, boolean isCreate) {
        if (request.getContactNumber() != null || isCreate) {
            user.setContactNumber(trimToNull(request.getContactNumber()));
        }
        if (request.getEmail() != null || isCreate) {
            user.setEmail(trimToNull(request.getEmail()));
        }
        if (request.getAddress() != null || isCreate) {
            user.setAddress(trimToNull(request.getAddress()));
        }
        if (request.getQualification() != null || isCreate) {
            user.setQualification(trimToNull(request.getQualification()));
        }
        if (request.getJoinDate() != null) {
            user.setJoinDate(request.getJoinDate());
        } else if (isCreate && user.getJoinDate() == null) {
            user.setJoinDate(LocalDate.now());
        }
        if (request.getMonthlySalary() != null) {
            if (request.getMonthlySalary().compareTo(BigDecimal.ZERO) < 0) {
                throw new RuntimeException("Monthly salary must be 0 or greater");
            }
            user.setMonthlySalary(request.getMonthlySalary().setScale(2, RoundingMode.HALF_UP));
        }
    }

    private UserAccountView toDto(UserAccount user) {
        UserAccountView dto = new UserAccountView();
        dto.setId(user.getId());
        dto.setUsername(user.getUsername());
        dto.setFullName(user.getFullName());
        dto.setStaffCode(user.getStaffCode());
        dto.setRole(user.getRole().name());
        dto.setStatus(user.getStatus());
        dto.setTenantId(user.getTenant() != null ? user.getTenant().getId() : null);
        dto.setCreatedDate(user.getCreatedAt());
        dto.setContactNumber(user.getContactNumber());
        dto.setEmail(user.getEmail());
        dto.setAddress(user.getAddress());
        dto.setJoinDate(user.getJoinDate());
        dto.setQualification(user.getQualification());
        dto.setMonthlySalary(user.getMonthlySalary());
        if (user.getDesignation() != null) {
            dto.setDesignationId(user.getDesignation().getId());
            dto.setDesignationName(user.getDesignation().getName());
        }
        return dto;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private UserAccountView toDtoWithPermissions(UserAccount user) {
        UserAccountView dto = toDto(user);
        if (user.getRole() == Role.STAFF) {
            dto.setPermissions(entitlementService.listStaffPermissions(user.getId()));
        }
        return dto;
    }
}
