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
 * Drops the old one-row-per-month unique key so salary amounts can allocate
 * across months the same way fee payments do (including partial months).
 * <p>
 * MySQL may be using {@code uk_salary_teacher_month (teacher_id, payment_month)} as the
 * supporting index for the {@code teacher_id} foreign key, so a plain teacher_id index
 * must exist before the unique index can be dropped.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class SalaryPaymentSchemaMigrator implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SalaryPaymentSchemaMigrator.class);
    private static final String TEACHER_INDEX = "idx_salary_payment_teacher_id";
    private static final String UNIQUE_INDEX = "uk_salary_teacher_month";

    private final JdbcTemplate jdbcTemplate;

    public SalaryPaymentSchemaMigrator(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!tableExists("salary_payment")) {
            return;
        }
        if (!indexExists("salary_payment", UNIQUE_INDEX)) {
            return;
        }

        ensureTeacherIdIndex();
        jdbcTemplate.execute("ALTER TABLE salary_payment DROP INDEX " + UNIQUE_INDEX);
        log.info("Dropped {} to allow fee-style salary month allocation", UNIQUE_INDEX);
    }

    private void ensureTeacherIdIndex() {
        if (indexExists("salary_payment", TEACHER_INDEX)) {
            return;
        }
        // Prefer a dedicated teacher_id index so the FK remains valid after the unique drop.
        Integer otherTeacherIndexes = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM information_schema.statistics
                WHERE table_schema = DATABASE()
                  AND table_name = 'salary_payment'
                  AND column_name = 'teacher_id'
                  AND seq_in_index = 1
                  AND index_name <> ?
                """,
                Integer.class,
                UNIQUE_INDEX);
        if (otherTeacherIndexes != null && otherTeacherIndexes > 0) {
            return;
        }
        jdbcTemplate.execute(
                "CREATE INDEX " + TEACHER_INDEX + " ON salary_payment (teacher_id)");
        log.info("Created {} so teacher FK can survive unique-index drop", TEACHER_INDEX);
    }

    private boolean tableExists(String tableName) {
        Integer tables = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM information_schema.tables
                WHERE table_schema = DATABASE() AND table_name = ?
                """,
                Integer.class,
                tableName);
        return tables != null && tables > 0;
    }

    private boolean indexExists(String tableName, String indexName) {
        Integer indexes = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM information_schema.statistics
                WHERE table_schema = DATABASE()
                  AND table_name = ?
                  AND index_name = ?
                """,
                Integer.class,
                tableName,
                indexName);
        return indexes != null && indexes > 0;
    }
}
