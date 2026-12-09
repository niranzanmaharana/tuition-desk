package com.tuitiondesk.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ensures {@code user_account.role} can store the current Role enum values, then remaps legacy names.
 * Must run before {@link DataInitializer}.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RoleDataMigrator implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(RoleDataMigrator.class);

    private final JdbcTemplate jdbcTemplate;

    public RoleDataMigrator(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Integer tables = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM information_schema.tables
                WHERE table_schema = DATABASE() AND table_name = 'user_account'
                """,
                Integer.class);
        if (tables == null || tables == 0) {
            log.info("user_account not created yet; skipping role column migration");
            return;
        }

        jdbcTemplate.execute(
                "ALTER TABLE user_account MODIFY COLUMN role VARCHAR(30) NOT NULL");

        int admin = jdbcTemplate.update(
                "UPDATE user_account SET role = 'ORG_ADMIN' WHERE role = 'ADMIN'");
        int toStaff = jdbcTemplate.update(
                """
                UPDATE user_account SET role = 'STAFF'
                WHERE role IN ('MANAGER', 'REGISTRAR', 'FINANCE', 'REPORTS')
                """);

        if (admin + toStaff > 0) {
            log.info(
                    "Migrated legacy roles: ADMIN→ORG_ADMIN ({}), MANAGER/REGISTRAR/FINANCE/REPORTS→STAFF ({})",
                    admin, toStaff);
        } else {
            log.info("user_account.role ensured as VARCHAR(30); no legacy role rows to remap");
        }
    }
}
