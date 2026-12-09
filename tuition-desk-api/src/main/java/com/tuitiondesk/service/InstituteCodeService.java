package com.tuitiondesk.service;

import com.tuitiondesk.entity.Student;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entity.UserAccount;
import com.tuitiondesk.repository.StudentRepository;
import com.tuitiondesk.repository.TenantRepository;
import com.tuitiondesk.repository.UserAccountRepository;
import com.tuitiondesk.util.InstituteCodeGenerator;
import org.springframework.stereotype.Service;

@Service
public class InstituteCodeService {

    private final TenantRepository tenantRepository;
    private final StudentRepository studentRepository;
    private final UserAccountRepository userAccountRepository;

    public InstituteCodeService(
            TenantRepository tenantRepository,
            StudentRepository studentRepository,
            UserAccountRepository userAccountRepository) {
        this.tenantRepository = tenantRepository;
        this.studentRepository = studentRepository;
        this.userAccountRepository = userAccountRepository;
    }

    public String nextTenantCode(String instituteName) {
        String prefix = InstituteCodeGenerator.deriveNamePrefix(instituteName);
        if ("PLATFORM".equals(prefix) || prefix.startsWith("PLAT")) {
            prefix = "INST";
        }
        String yy = InstituteCodeGenerator.currentYearSuffix();
        int serial = nextGlobalTenantSerial();
        String code;
        do {
            if (serial > 9999) {
                throw new RuntimeException("Tenant code serial limit reached for this year");
            }
            code = InstituteCodeGenerator.tenantCode(prefix, yy, serial);
            serial++;
        } while (tenantRepository.existsByCodeIgnoreCase(code));
        return code;
    }

    public String nextStudentRegistrationNumber(Tenant tenant) {
        String prefix = InstituteCodeGenerator.tenantLetterPrefix(tenant.getCode(), tenant.getName());
        String yy = InstituteCodeGenerator.currentYearSuffix();
        int serial = nextStudentSerial(tenant.getId(), prefix, yy);
        String code;
        do {
            if (serial > 9999) {
                throw new RuntimeException("Student registration serial limit reached for this year");
            }
            code = InstituteCodeGenerator.studentCode(prefix, yy, serial);
            serial++;
        } while (studentRepository.existsByTenantIdAndRegistrationNumberIgnoreCase(tenant.getId(), code));
        return code;
    }

    public String nextStaffCode(Tenant tenant) {
        String prefix = InstituteCodeGenerator.tenantLetterPrefix(tenant.getCode(), tenant.getName());
        String yy = InstituteCodeGenerator.currentYearSuffix();
        int serial = nextStaffSerial(tenant.getId(), prefix, yy);
        String code;
        do {
            if (serial > 9999) {
                throw new RuntimeException("Staff code serial limit reached for this year");
            }
            code = InstituteCodeGenerator.staffCode(prefix, yy, serial);
            serial++;
        } while (userAccountRepository.existsByTenantIdAndStaffCodeIgnoreCase(tenant.getId(), code));
        return code;
    }

    private int nextGlobalTenantSerial() {
        int max = 0;
        for (String existing : tenantRepository.findAllCodes()) {
            Integer seq = InstituteCodeGenerator.parseTrailingSequence(existing);
            if (seq != null) {
                max = Math.max(max, seq);
            }
        }
        return max + 1;
    }

    private int nextStudentSerial(Long tenantId, String prefix, String yy) {
        int max = 0;
        for (Student student : studentRepository.findByTenantIdOrderByFullNameAsc(tenantId)) {
            String code = student.getRegistrationNumber();
            if (!InstituteCodeGenerator.isStudentCodeForYear(code, prefix, yy)) {
                continue;
            }
            Integer seq = InstituteCodeGenerator.parseTrailingSequence(code);
            if (seq != null) {
                max = Math.max(max, seq);
            }
        }
        return max + 1;
    }

    private int nextStaffSerial(Long tenantId, String prefix, String yy) {
        int max = 0;
        for (UserAccount user : userAccountRepository.findByTenantIdOrderByUsernameAsc(tenantId)) {
            String code = user.getStaffCode();
            if (!InstituteCodeGenerator.isStaffCodeForYear(code, prefix, yy)) {
                continue;
            }
            Integer seq = InstituteCodeGenerator.parseTrailingSequence(code);
            if (seq != null) {
                max = Math.max(max, seq);
            }
        }
        return max + 1;
    }
}
