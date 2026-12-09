package com.tuitiondesk.config;

import com.tuitiondesk.entity.Role;
import com.tuitiondesk.entity.Student;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entity.UserAccount;
import com.tuitiondesk.repository.StudentRepository;
import com.tuitiondesk.repository.TenantRepository;
import com.tuitiondesk.repository.UserAccountRepository;
import com.tuitiondesk.service.InstituteCodeService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ensures institute identity columns/indexes exist and backfills codes for legacy rows.
 */
@Component
@Order(54)
public class InstituteCodeSchemaMigrator implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(InstituteCodeSchemaMigrator.class);

    private final JdbcTemplate jdbcTemplate;
    private final TenantRepository tenantRepository;
    private final StudentRepository studentRepository;
    private final UserAccountRepository userAccountRepository;
    private final InstituteCodeService instituteCodeService;

    public InstituteCodeSchemaMigrator(
            JdbcTemplate jdbcTemplate,
            TenantRepository tenantRepository,
            StudentRepository studentRepository,
            UserAccountRepository userAccountRepository,
            InstituteCodeService instituteCodeService) {
        this.jdbcTemplate = jdbcTemplate;
        this.tenantRepository = tenantRepository;
        this.studentRepository = studentRepository;
        this.userAccountRepository = userAccountRepository;
        this.instituteCodeService = instituteCodeService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        ensureColumn("student", "registration_number", "VARCHAR(32) NULL");
        ensureColumn("user_account", "staff_code", "VARCHAR(32) NULL");
        ensureIndex(
                "student",
                "uk_student_tenant_registration_number",
                "CREATE UNIQUE INDEX uk_student_tenant_registration_number ON student (tenant_id, registration_number)");
        ensureIndex(
                "user_account",
                "uk_user_tenant_staff_code",
                "CREATE UNIQUE INDEX uk_user_tenant_staff_code ON user_account (tenant_id, staff_code)");
        backfillMissingCodes();
    }

    private void backfillMissingCodes() {
        int students = 0;
        int staff = 0;
        for (Tenant tenant : tenantRepository.findAll()) {
            for (Student student : studentRepository.findByTenantIdOrderByFullNameAsc(tenant.getId())) {
                if (student.getRegistrationNumber() == null || student.getRegistrationNumber().isBlank()) {
                    student.setRegistrationNumber(instituteCodeService.nextStudentRegistrationNumber(tenant));
                    studentRepository.save(student);
                    students++;
                }
            }
            // ORG_ADMIN first so they receive ...E0001 when backfilling
            for (UserAccount user : userAccountRepository.findByTenantIdAndRoleOrderByUsernameAsc(
                    tenant.getId(), Role.ORG_ADMIN)) {
                if (user.getStaffCode() == null || user.getStaffCode().isBlank()) {
                    user.setStaffCode(instituteCodeService.nextStaffCode(tenant));
                    userAccountRepository.save(user);
                    staff++;
                }
            }
            for (UserAccount user : userAccountRepository.findByTenantIdAndRoleOrderByUsernameAsc(
                    tenant.getId(), Role.STAFF)) {
                if (user.getStaffCode() == null || user.getStaffCode().isBlank()) {
                    user.setStaffCode(instituteCodeService.nextStaffCode(tenant));
                    userAccountRepository.save(user);
                    staff++;
                }
            }
        }
        if (students > 0 || staff > 0) {
            log.info("Backfilled institute codes: {} students, {} staff", students, staff);
        }
    }

    private void ensureColumn(String table, String column, String definition) {
        if (!tableExists(table) || columnExists(table, column)) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
        log.info("Added {}.{}", table, column);
    }

    private void ensureIndex(String table, String indexName, String ddl) {
        if (!tableExists(table) || indexExists(table, indexName)) {
            return;
        }
        try {
            jdbcTemplate.execute(ddl);
            log.info("Created index {}", indexName);
        } catch (Exception ex) {
            log.warn("Could not create index {}: {}", indexName, ex.getMessage());
        }
    }

    private boolean tableExists(String table) {
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM information_schema.tables
                WHERE table_schema = DATABASE() AND table_name = ?
                """,
                Integer.class,
                table);
        return count != null && count > 0;
    }

    private boolean columnExists(String table, String column) {
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM information_schema.columns
                WHERE table_schema = DATABASE() AND table_name = ? AND column_name = ?
                """,
                Integer.class,
                table,
                column);
        return count != null && count > 0;
    }

    private boolean indexExists(String table, String indexName) {
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM information_schema.statistics
                WHERE table_schema = DATABASE() AND table_name = ? AND index_name = ?
                """,
                Integer.class,
                table,
                indexName);
        return count != null && count > 0;
    }
}
