package com.tuitiondesk.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Salary payment schema fixes:
 * <ul>
 *   <li>Drop the old one-row-per-month unique key so amounts can allocate across months.</li>
 *   <li>Retire legacy {@code teacher_id} after Teacher→Staff remaps to {@code staff_user_id}
 *       (Hibernate no longer maps teacher_id; NOT NULL blocks new inserts).</li>
 * </ul>
 * Runs after {@link TeacherToStaffSalaryMigrator} ({@code @Order(52)}) so remapped rows
 * can drop {@code teacher_id} in the same boot when safe.
 */
@Component
@Order(53)
public class SalaryPaymentSchemaMigrator implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SalaryPaymentSchemaMigrator.class);
    private static final String TEACHER_INDEX = "idx_salary_payment_teacher_id";
    private static final String UNIQUE_INDEX = "uk_salary_teacher_month";
    private static final String STAFF_INDEX = "idx_salary_payment_staff_user_id";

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
        ensureStaffUserColumn();
        dropLegacyUniqueIndexIfPresent();
        retireTeacherIdColumn();
        ensureStaffUserIndex();
    }

    private void ensureStaffUserColumn() {
        if (columnExists("salary_payment", "staff_user_id")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE salary_payment ADD COLUMN staff_user_id BIGINT NULL");
        log.info("Added salary_payment.staff_user_id");
    }

    private void dropLegacyUniqueIndexIfPresent() {
        if (!indexExists("salary_payment", UNIQUE_INDEX)) {
            return;
        }
        // MySQL may use the unique index as the supporting index for the teacher_id FK.
        if (columnExists("salary_payment", "teacher_id")) {
            ensureTeacherIdIndex();
        }
        jdbcTemplate.execute("ALTER TABLE salary_payment DROP INDEX " + UNIQUE_INDEX);
        log.info("Dropped {} to allow fee-style salary month allocation", UNIQUE_INDEX);
    }

    /**
     * Legacy teacher_id is unused by the entity. Make it nullable first (unblocks inserts),
     * then drop FK + column when every row has staff_user_id or the table is empty of orphans.
     */
    private void retireTeacherIdColumn() {
        if (!columnExists("salary_payment", "teacher_id")) {
            return;
        }

        if (!isColumnNullable("salary_payment", "teacher_id")) {
            jdbcTemplate.execute("ALTER TABLE salary_payment MODIFY COLUMN teacher_id BIGINT NULL");
            log.info("Made salary_payment.teacher_id nullable so staff_user_id-only inserts work");
        }

        Integer orphans = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM salary_payment
                WHERE staff_user_id IS NULL AND teacher_id IS NOT NULL
                """,
                Integer.class);
        if (orphans != null && orphans > 0) {
            log.warn(
                    "Leaving salary_payment.teacher_id in place: {} row(s) still lack staff_user_id",
                    orphans);
            return;
        }

        dropForeignKeysReferencingColumn("salary_payment", "teacher_id");
        dropIndexesForColumn("salary_payment", "teacher_id");
        jdbcTemplate.execute("ALTER TABLE salary_payment DROP COLUMN teacher_id");
        log.info("Dropped legacy salary_payment.teacher_id after staff_user_id migration");
    }

    private void ensureStaffUserIndex() {
        if (!columnExists("salary_payment", "staff_user_id") || indexExists("salary_payment", STAFF_INDEX)) {
            return;
        }
        Integer other = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM information_schema.statistics
                WHERE table_schema = DATABASE()
                  AND table_name = 'salary_payment'
                  AND column_name = 'staff_user_id'
                  AND seq_in_index = 1
                """,
                Integer.class);
        if (other != null && other > 0) {
            return;
        }
        jdbcTemplate.execute("CREATE INDEX " + STAFF_INDEX + " ON salary_payment (staff_user_id)");
        log.info("Created {}", STAFF_INDEX);
    }

    private void ensureTeacherIdIndex() {
        if (indexExists("salary_payment", TEACHER_INDEX)) {
            return;
        }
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

    private void dropForeignKeysReferencingColumn(String tableName, String columnName) {
        jdbcTemplate.query(
                """
                SELECT CONSTRAINT_NAME FROM information_schema.KEY_COLUMN_USAGE
                WHERE table_schema = DATABASE()
                  AND table_name = ?
                  AND column_name = ?
                  AND referenced_table_name IS NOT NULL
                """,
                (rs, rowNum) -> rs.getString(1),
                tableName,
                columnName).forEach(fkName -> {
            jdbcTemplate.execute("ALTER TABLE " + tableName + " DROP FOREIGN KEY " + fkName);
            log.info("Dropped FK {} on {}.{}", fkName, tableName, columnName);
        });
    }

    private void dropIndexesForColumn(String tableName, String columnName) {
        jdbcTemplate.query(
                """
                SELECT DISTINCT index_name FROM information_schema.statistics
                WHERE table_schema = DATABASE()
                  AND table_name = ?
                  AND column_name = ?
                  AND index_name <> 'PRIMARY'
                """,
                (rs, rowNum) -> rs.getString(1),
                tableName,
                columnName).forEach(indexName -> {
            jdbcTemplate.execute("ALTER TABLE " + tableName + " DROP INDEX " + indexName);
            log.info("Dropped index {} on {}.{}", indexName, tableName, columnName);
        });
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

    private boolean columnExists(String tableName, String columnName) {
        Integer cols = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM information_schema.columns
                WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?
                """,
                Integer.class,
                tableName,
                columnName);
        return cols != null && cols > 0;
    }

    private boolean isColumnNullable(String tableName, String columnName) {
        String nullable = jdbcTemplate.query(
                """
                SELECT IS_NULLABLE FROM information_schema.columns
                WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?
                """,
                rs -> rs.next() ? rs.getString(1) : null,
                tableName,
                columnName);
        return "YES".equalsIgnoreCase(nullable);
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
