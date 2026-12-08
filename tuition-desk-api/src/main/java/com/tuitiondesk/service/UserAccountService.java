package com.tuitiondesk.service;

import com.tuitiondesk.view.UserAccountView;
import com.tuitiondesk.entity.Role;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entity.UserAccount;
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

    private static final Set<Role> TENANT_ROLES = EnumSet.of(
            Role.ORG_ADMIN, Role.MANAGER, Role.REGISTRAR);

    private final UserAccountRepository userAccountRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;

    public UserAccountService(
            UserAccountRepository userAccountRepository,
            TenantRepository tenantRepository,
            PasswordEncoder passwordEncoder) {
        this.userAccountRepository = userAccountRepository;
        this.tenantRepository = tenantRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public List<UserAccountView> listUsers() {
        Long tenantId = TenantContext.requireTenantId();
        return userAccountRepository.findByTenantIdOrderByUsernameAsc(tenantId).stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    public UserAccountView createUser(UserAccountView request) {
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
        return toDto(userAccountRepository.save(user));
    }

    public UserAccountView updateUser(Long id, UserAccountView request) {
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
        return toDto(userAccountRepository.save(user));
    }

    public void resetPassword(Long id, String password) {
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

    private boolean isCurrentUser(Long userId) {
        TenantContext.AuthPrincipal principal = TenantContext.get();
        return principal != null && userId != null && userId.equals(principal.userId());
    }

    private Role parseTenantRole(String roleName) {
        Role role = Role.valueOf(roleName.trim().toUpperCase());
        if (!TENANT_ROLES.contains(role)) {
            throw new RuntimeException("Invalid tenant role: " + roleName);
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
}
