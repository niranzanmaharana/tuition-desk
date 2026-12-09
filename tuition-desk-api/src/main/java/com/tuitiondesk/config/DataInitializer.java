package com.tuitiondesk.config;

import com.tuitiondesk.entity.Role;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entity.UserAccount;
import com.tuitiondesk.repository.TenantRepository;
import com.tuitiondesk.repository.UserAccountRepository;
import com.tuitiondesk.service.EntitlementService;
import com.tuitiondesk.service.InstituteCodeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(100) // after RoleDataMigrator widens/remaps role column
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserAccountRepository userAccountRepository;
    private final TenantRepository tenantRepository;
    private final PasswordEncoder passwordEncoder;
    private final EntitlementService entitlementService;
    private final InstituteCodeService instituteCodeService;

    public DataInitializer(
            UserAccountRepository userAccountRepository,
            TenantRepository tenantRepository,
            PasswordEncoder passwordEncoder,
            EntitlementService entitlementService,
            InstituteCodeService instituteCodeService) {
        this.userAccountRepository = userAccountRepository;
        this.tenantRepository = tenantRepository;
        this.passwordEncoder = passwordEncoder;
        this.entitlementService = entitlementService;
        this.instituteCodeService = instituteCodeService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userAccountRepository.count() > 0) {
            return;
        }

        UserAccount platform = new UserAccount();
        platform.setTenant(null);
        platform.setUsername("platform");
        platform.setPasswordHash(passwordEncoder.encode("platform123"));
        platform.setFullName("Platform Administrator");
        platform.setRole(Role.PLATFORM_ADMIN);
        platform.setStatus("ACTIVE");
        userAccountRepository.save(platform);

        String demoName = "Demo Tuition Center";
        Tenant demo = new Tenant(demoName, instituteCodeService.nextTenantCode(demoName));
        demo.setStatus("ACTIVE");
        demo = tenantRepository.save(demo);
        entitlementService.grantCoreToTenant(demo);

        UserAccount demoAdmin = new UserAccount();
        demoAdmin.setTenant(demo);
        demoAdmin.setUsername("admin");
        demoAdmin.setPasswordHash(passwordEncoder.encode("admin123"));
        demoAdmin.setFullName("Demo Admin");
        demoAdmin.setRole(Role.ORG_ADMIN);
        demoAdmin.setStatus("ACTIVE");
        demoAdmin.setStaffCode(instituteCodeService.nextStaffCode(demo));
        userAccountRepository.save(demoAdmin);

        log.info("Seeded PLATFORM_ADMIN (platform/platform123) and demo ORG_ADMIN (admin/admin123)");
    }
}
