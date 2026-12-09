package com.tuitiondesk.config;

import com.tuitiondesk.entity.Designation;
import com.tuitiondesk.entity.Role;
import com.tuitiondesk.entity.Teacher;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entity.UserAccount;
import com.tuitiondesk.repository.DesignationRepository;
import com.tuitiondesk.repository.TeacherRepository;
import com.tuitiondesk.repository.UserAccountRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Converts legacy Teacher faculty rows into STAFF UserAccounts and remaps salary_payment FKs.
 */
@Component
@Order(52)
public class TeacherToStaffSalaryMigrator implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(TeacherToStaffSalaryMigrator.class);

    private final JdbcTemplate jdbcTemplate;
    private final TeacherRepository teacherRepository;
    private final UserAccountRepository userAccountRepository;
    private final DesignationRepository designationRepository;
    private final PasswordEncoder passwordEncoder;

    public TeacherToStaffSalaryMigrator(
            JdbcTemplate jdbcTemplate,
            TeacherRepository teacherRepository,
            UserAccountRepository userAccountRepository,
            DesignationRepository designationRepository,
            PasswordEncoder passwordEncoder) {
        this.jdbcTemplate = jdbcTemplate;
        this.teacherRepository = teacherRepository;
        this.userAccountRepository = userAccountRepository;
        this.designationRepository = designationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (!tableExists("teacher")) {
            return;
        }
        ensureStaffUserColumn();

        List<Teacher> teachers = teacherRepository.findAll();
        if (teachers.isEmpty()) {
            remapOrphanSalaries();
            return;
        }

        Map<Long, Long> teacherToStaff = new HashMap<>();
        int created = 0;
        for (Teacher teacher : teachers) {
            if (teacher.getTenant() == null || teacher.getId() == null) {
                continue;
            }
            Long existing = findMappedStaffId(teacher.getId());
            if (existing != null) {
                teacherToStaff.put(teacher.getId(), existing);
                continue;
            }
            UserAccount staff = createStaffFromTeacher(teacher);
            teacherToStaff.put(teacher.getId(), staff.getId());
            created++;
            storeMapping(teacher.getId(), staff.getId());
        }

        int remapped = 0;
        if (columnExists("salary_payment", "teacher_id") && columnExists("salary_payment", "staff_user_id")) {
            for (Map.Entry<Long, Long> entry : teacherToStaff.entrySet()) {
                remapped += jdbcTemplate.update(
                        "UPDATE salary_payment SET staff_user_id = ? WHERE teacher_id = ? AND (staff_user_id IS NULL OR staff_user_id = 0)",
                        entry.getValue(),
                        entry.getKey());
            }
        }

        if (created > 0 || remapped > 0) {
            log.info(
                    "Teacher→Staff migration: created {} staff account(s), remapped {} salary payment row(s)",
                    created,
                    remapped);
        }
    }

    private UserAccount createStaffFromTeacher(Teacher teacher) {
        Tenant tenant = teacher.getTenant();
        Designation designation = ensureTeacherDesignation(tenant);

        String base = "teacher" + teacher.getId();
        String username = base;
        int suffix = 1;
        while (userAccountRepository.existsByUsernameIgnoreCase(username)) {
            username = base + "_" + suffix++;
        }

        UserAccount user = new UserAccount();
        user.setTenant(tenant);
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setFullName(teacher.getFullName());
        user.setRole(Role.STAFF);
        user.setStatus(teacher.getStatus() != null ? teacher.getStatus() : "ACTIVE");
        user.setDesignation(designation);
        user.setContactNumber(teacher.getContactNumber());
        user.setEmail(teacher.getEmail());
        user.setAddress(teacher.getAddress());
        user.setJoinDate(teacher.getJoinDate());
        user.setMonthlySalary(teacher.getMonthlySalary());
        return userAccountRepository.save(user);
    }

    private Designation ensureTeacherDesignation(Tenant tenant) {
        return designationRepository
                .findByTenantIdOrderByNameAsc(tenant.getId())
                .stream()
                .filter(d -> "Teacher".equalsIgnoreCase(d.getName()))
                .findFirst()
                .orElseGet(() -> {
                    Designation d = new Designation();
                    d.setTenant(tenant);
                    d.setName("Teacher");
                    d.setDescription("Migrated from legacy Teacher faculty records");
                    d.setStatus("ACTIVE");
                    return designationRepository.save(d);
                });
    }

    private void ensureStaffUserColumn() {
        if (!tableExists("salary_payment") || columnExists("salary_payment", "staff_user_id")) {
            return;
        }
        jdbcTemplate.execute("ALTER TABLE salary_payment ADD COLUMN staff_user_id BIGINT NULL");
        log.info("Added salary_payment.staff_user_id for Teacher→Staff migration");
    }

    private void storeMapping(Long teacherId, Long staffUserId) {
        ensureMappingTable();
        jdbcTemplate.update(
                "INSERT INTO teacher_staff_map (teacher_id, staff_user_id) VALUES (?, ?) "
                        + "ON DUPLICATE KEY UPDATE staff_user_id = VALUES(staff_user_id)",
                teacherId,
                staffUserId);
    }

    private Long findMappedStaffId(Long teacherId) {
        ensureMappingTable();
        List<Long> ids = jdbcTemplate.query(
                "SELECT staff_user_id FROM teacher_staff_map WHERE teacher_id = ?",
                (rs, rowNum) -> rs.getLong(1),
                teacherId);
        return ids.isEmpty() ? null : ids.get(0);
    }

    private void ensureMappingTable() {
        jdbcTemplate.execute(
                """
                CREATE TABLE IF NOT EXISTS teacher_staff_map (
                  teacher_id BIGINT PRIMARY KEY,
                  staff_user_id BIGINT NOT NULL
                )
                """);
    }

    private void remapOrphanSalaries() {
        // nothing when no teachers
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
}
