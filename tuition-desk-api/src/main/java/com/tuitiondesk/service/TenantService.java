package com.tuitiondesk.service;

import com.tuitiondesk.view.CreateTenantAdminRequestView;
import com.tuitiondesk.view.TenantView;
import com.tuitiondesk.view.UserAccountView;
import com.tuitiondesk.entity.Role;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entity.UserAccount;
import com.tuitiondesk.repository.TenantRepository;
import com.tuitiondesk.repository.UserAccountRepository;
import com.tuitiondesk.util.TenantLogoSupport;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@Transactional
public class TenantService {

    private final TenantRepository tenantRepository;
    private final UserAccountRepository userAccountRepository;
    private final PasswordEncoder passwordEncoder;
    private final LogoStorageService logoStorageService;
    private final EntitlementService entitlementService;

    public TenantService(
            TenantRepository tenantRepository,
            UserAccountRepository userAccountRepository,
            PasswordEncoder passwordEncoder,
            LogoStorageService logoStorageService,
            EntitlementService entitlementService) {
        this.tenantRepository = tenantRepository;
        this.userAccountRepository = userAccountRepository;
        this.passwordEncoder = passwordEncoder;
        this.logoStorageService = logoStorageService;
        this.entitlementService = entitlementService;
    }

    @Transactional(readOnly = true)
    public List<TenantView> listTenants() {
        return tenantRepository.findAll().stream()
                .map(this::toDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public TenantView getTenant(Long id) {
        return toDto(requireTenant(id));
    }

    public TenantView createTenant(TenantView request) {
        String name = request.getName().trim();
        String code = generateTenantCode(name);
        Tenant tenant = new Tenant(name, code);
        tenant.setStatus("ACTIVE");
        applyContactFields(tenant, request);
        Tenant saved = tenantRepository.save(tenant);
        entitlementService.grantCoreToTenant(saved);
        return toDto(saved);
    }

    /**
     * Builds an alphanumeric prefix from the institute name and appends a 4-digit serial,
     * e.g. "Bright Minds" → bright0001.
     */
    private String generateTenantCode(String name) {
        String prefix = deriveCodePrefix(name);
        int serial = nextSerialNumber();
        String code;
        do {
            if (serial > 9999) {
                throw new RuntimeException("Tenant code serial limit reached");
            }
            code = prefix + String.format("%04d", serial);
            serial++;
        } while (tenantRepository.existsByCodeIgnoreCase(code)
                || AuthService.PLATFORM_TENANT_CODE.equalsIgnoreCase(code));
        return code;
    }

    private String deriveCodePrefix(String name) {
        String cleaned = name == null ? "" : name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "");
        if (cleaned.isEmpty()) {
            cleaned = "inst";
        }
        if (cleaned.length() > 8) {
            cleaned = cleaned.substring(0, 8);
        }
        if (AuthService.PLATFORM_TENANT_CODE.equals(cleaned)
                || cleaned.startsWith(AuthService.PLATFORM_TENANT_CODE)) {
            cleaned = "inst";
        }
        return cleaned;
    }

    private int nextSerialNumber() {
        int max = 0;
        for (String existing : tenantRepository.findAllCodes()) {
            if (existing == null || existing.length() < 4) {
                continue;
            }
            String tail = existing.substring(existing.length() - 4);
            if (tail.chars().allMatch(Character::isDigit)) {
                max = Math.max(max, Integer.parseInt(tail));
            }
        }
        return max + 1;
    }

    public TenantView updateTenant(Long id, TenantView request) {
        Tenant tenant = requireTenant(id);
        if (request.getName() != null && !request.getName().isBlank()) {
            tenant.setName(request.getName().trim());
        }
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            tenant.setStatus(request.getStatus().trim().toUpperCase());
        }
        applyContactFields(tenant, request);
        return toDto(tenantRepository.save(tenant));
    }

    public TenantView uploadLogo(Long id, MultipartFile file) {
        Tenant tenant = requireTenant(id);
        logoStorageService.storeLogo(tenant, file);
        return toDto(tenantRepository.save(tenant));
    }

    public TenantView clearLogo(Long id) {
        Tenant tenant = requireTenant(id);
        logoStorageService.clearLogo(tenant);
        return toDto(tenantRepository.save(tenant));
    }

    @Transactional(readOnly = true)
    public OrgSettingsService.LogoPayload getLogo(Long id) {
        Tenant tenant = requireTenant(id);
        return new OrgSettingsService.LogoPayload(
                logoStorageService.readLogoBytes(tenant),
                logoStorageService.contentTypeFor(tenant));
    }

    @Transactional(readOnly = true)
    public List<UserAccountView> listAdmins(Long tenantId) {
        requireTenant(tenantId);
        return userAccountRepository.findByTenantIdAndRoleOrderByUsernameAsc(tenantId, Role.ORG_ADMIN).stream()
                .map(this::toUserDto)
                .collect(Collectors.toList());
    }

    /**
     * Creates a new tenant ORG_ADMIN. Existing accounts cannot be updated or have passwords reset
     * by the platform admin.
     */
    public UserAccountView createAdmin(Long tenantId, CreateTenantAdminRequestView request) {
        Tenant tenant = requireTenant(tenantId);

        String username = request.getUsername().trim();
        if (userAccountRepository.existsByUsernameIgnoreCase(username)) {
            throw new RuntimeException("Username already exists");
        }

        UserAccount user = new UserAccount();
        user.setUsername(username);
        user.setTenant(tenant);
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName() != null && !request.getFullName().isBlank()
                ? request.getFullName().trim()
                : username);
        user.setRole(Role.ORG_ADMIN);
        user.setStatus("ACTIVE");

        return toUserDto(userAccountRepository.save(user));
    }

    private void applyContactFields(Tenant tenant, TenantView request) {
        if (request.getAddress() != null) {
            tenant.setAddress(TenantLogoSupport.blankToNull(request.getAddress()));
        }
        if (request.getCity() != null) {
            tenant.setCity(TenantLogoSupport.blankToNull(request.getCity()));
        }
        if (request.getEmail() != null) {
            tenant.setEmail(TenantLogoSupport.blankToNull(request.getEmail()));
        }
        if (request.getContactNumber() != null) {
            tenant.setContactNumber(TenantLogoSupport.blankToNull(request.getContactNumber()));
        }
        if (request.getWebsite() != null) {
            tenant.setWebsite(TenantLogoSupport.blankToNull(request.getWebsite()));
        }
    }

    private Tenant requireTenant(Long id) {
        return tenantRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Tenant not found"));
    }

    private TenantView toDto(Tenant tenant) {
        TenantView dto = new TenantView();
        dto.setId(tenant.getId());
        dto.setName(tenant.getName());
        dto.setCode(tenant.getCode());
        dto.setStatus(tenant.getStatus());
        dto.setAddress(tenant.getAddress());
        dto.setCity(tenant.getCity());
        dto.setEmail(tenant.getEmail());
        dto.setContactNumber(tenant.getContactNumber());
        dto.setWebsite(tenant.getWebsite());
        dto.setHasLogo(tenant.hasLogo());
        dto.setLogoUrl(logoStorageService.toPublicUrl(tenant.getLogoPath()));
        dto.setAdminCount(userAccountRepository.countByTenantIdAndRole(tenant.getId(), Role.ORG_ADMIN));
        dto.setCreatedDate(tenant.getCreatedAt());
        return dto;
    }

    private UserAccountView toUserDto(UserAccount user) {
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
