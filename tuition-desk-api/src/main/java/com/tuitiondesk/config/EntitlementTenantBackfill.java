package com.tuitiondesk.config;

import com.tuitiondesk.service.EntitlementService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Grants Core entitlements to existing tenants that have none. */
@Component
@Order(110)
public class EntitlementTenantBackfill implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(EntitlementTenantBackfill.class);

    private final EntitlementService entitlementService;

    public EntitlementTenantBackfill(EntitlementService entitlementService) {
        this.entitlementService = entitlementService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        entitlementService.ensureCoreForAllTenants();
        log.info("Ensured Core entitlements for all tenants");
    }
}
