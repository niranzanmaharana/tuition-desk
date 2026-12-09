package com.tuitiondesk.config;

import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.entity.EntitlementModule;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entity.TenantModule;
import com.tuitiondesk.repository.EntitlementModuleRepository;
import com.tuitiondesk.repository.TenantModuleRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tenants that had the retired Teacher package get Staff + Salary modules enabled.
 */
@Component
@Order(51)
public class TeacherModuleEntitlementMigrator implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(TeacherModuleEntitlementMigrator.class);

    private final TenantModuleRepository tenantModuleRepository;
    private final EntitlementModuleRepository moduleRepository;

    public TeacherModuleEntitlementMigrator(
            TenantModuleRepository tenantModuleRepository,
            EntitlementModuleRepository moduleRepository) {
        this.tenantModuleRepository = tenantModuleRepository;
        this.moduleRepository = moduleRepository;
    }

    @Override
    @Transactional
    public void run(String... args) {
        EntitlementModule teacher = moduleRepository.findByCode(FeatureCodes.MODULE_TEACHER).orElse(null);
        EntitlementModule staff = moduleRepository.findByCode(FeatureCodes.MODULE_STAFF).orElse(null);
        EntitlementModule salary = moduleRepository.findByCode(FeatureCodes.MODULE_SALARY).orElse(null);
        if (teacher == null || staff == null || salary == null) {
            return;
        }

        int migrated = 0;
        for (TenantModule tm : tenantModuleRepository.findAll()) {
            if (tm.getModule() == null || !FeatureCodes.MODULE_TEACHER.equals(tm.getModule().getCode())) {
                continue;
            }
            if (!tm.isEnabled()) {
                continue;
            }
            Tenant tenant = tm.getTenant();
            if (tenant == null) {
                continue;
            }
            ensureEnabled(tenant, staff);
            ensureEnabled(tenant, salary);
            migrated++;
        }
        if (migrated > 0) {
            log.info("Migrated {} tenant(s) from MODULE_TEACHER entitlements to MODULE_STAFF + MODULE_SALARY", migrated);
        }
    }

    private void ensureEnabled(Tenant tenant, EntitlementModule module) {
        TenantModule tm = tenantModuleRepository
                .findByTenantIdAndModuleId(tenant.getId(), module.getId())
                .orElseGet(TenantModule::new);
        tm.setTenant(tenant);
        tm.setModule(module);
        tm.setEnabled(true);
        tenantModuleRepository.save(tm);
    }
}