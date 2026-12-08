package com.tuitiondesk.service;

import com.tuitiondesk.entity.Teacher;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.repository.TeacherRepository;
import com.tuitiondesk.repository.TenantRepository;
import com.tuitiondesk.repository.spec.TeacherSpecs;
import com.tuitiondesk.security.TenantContext;
import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.view.TeacherView;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class TeacherService {

    private final TeacherRepository teacherRepository;
    private final TenantRepository tenantRepository;
    private final EntitlementService entitlementService;

    public TeacherService(
            TeacherRepository teacherRepository,
            TenantRepository tenantRepository,
            EntitlementService entitlementService) {
        this.teacherRepository = teacherRepository;
        this.tenantRepository = tenantRepository;
        this.entitlementService = entitlementService;
    }

    public TeacherView createTeacher(TeacherView request) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_TEACHER_CRUD, true);
        Long tenantId = TenantContext.requireTenantId();
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found"));

        Teacher teacher = convertToEntity(request);
        teacher.setTenant(tenant);
        if (teacher.getJoinDate() == null) {
            teacher.setJoinDate(LocalDate.now());
        }
        teacher.setMonthlySalary(normalizeSalary(request.getMonthlySalary()));
        return convertToDTO(teacherRepository.save(teacher));
    }

    public PageResponseView<TeacherView> searchTeachers(
            int page,
            int size,
            String name,
            LocalDate joinedFrom,
            LocalDate joinedTo,
            boolean includeInactive) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_TEACHER_CRUD, false);
        Long tenantId = TenantContext.requireTenantId();
        int pageIndex = Math.max(page, 0);
        int pageSize = size > 0 ? Math.min(size, 100) : 20;

        Specification<Teacher> spec = Specification
                .where(TeacherSpecs.tenantId(tenantId))
                .and(TeacherSpecs.activeUnlessIncluded(includeInactive))
                .and(TeacherSpecs.nameContains(name))
                .and(TeacherSpecs.joinedBetween(joinedFrom, joinedTo));

        Page<Teacher> result = teacherRepository.findAll(
                spec,
                PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.ASC, "fullName")));

        List<TeacherView> content = result.getContent().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
        return PageResponseView.map(result, content);
    }

    public List<TeacherView> getAllTeachers() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_TEACHER_CRUD, false);
        Long tenantId = TenantContext.requireTenantId();
        return teacherRepository.findByTenantIdOrderByFullNameAsc(tenantId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public List<TeacherView> getActiveTeachers() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_TEACHER_CRUD, false);
        Long tenantId = TenantContext.requireTenantId();
        return teacherRepository.findByTenantIdAndStatusOrderByFullNameAsc(tenantId, "ACTIVE").stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public TeacherView getTeacherById(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_TEACHER_CRUD, false);
        return convertToDTO(requireTeacher(id));
    }

    public TeacherView updateTeacher(Long id, TeacherView request) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_TEACHER_CRUD, true);
        Teacher existing = requireTeacher(id);
        existing.setFullName(request.getFullName().trim());
        existing.setContactNumber(blankToNull(request.getContactNumber()));
        existing.setEmail(blankToNull(request.getEmail()));
        existing.setAddress(blankToNull(request.getAddress()));
        if (request.getJoinDate() != null) {
            existing.setJoinDate(request.getJoinDate());
        }
        existing.setMonthlySalary(normalizeSalary(request.getMonthlySalary()));
        if (request.getStatus() != null && !request.getStatus().isBlank()) {
            existing.setStatus(request.getStatus().trim().toUpperCase());
        }
        return convertToDTO(teacherRepository.save(existing));
    }

    public void deleteTeacher(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_TEACHER_CRUD, true);
        Teacher teacher = requireTeacher(id);
        teacher.setStatus("INACTIVE");
        teacherRepository.save(teacher);
    }

    private Teacher requireTeacher(Long id) {
        Long tenantId = TenantContext.requireTenantId();
        return teacherRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new RuntimeException("Teacher not found"));
    }

    private Teacher convertToEntity(TeacherView dto) {
        Teacher teacher = new Teacher();
        teacher.setFullName(dto.getFullName().trim());
        teacher.setContactNumber(blankToNull(dto.getContactNumber()));
        teacher.setEmail(blankToNull(dto.getEmail()));
        teacher.setAddress(blankToNull(dto.getAddress()));
        teacher.setJoinDate(dto.getJoinDate());
        teacher.setMonthlySalary(normalizeSalary(dto.getMonthlySalary()));
        teacher.setStatus(dto.getStatus() != null && !dto.getStatus().isBlank()
                ? dto.getStatus().trim().toUpperCase()
                : "ACTIVE");
        return teacher;
    }

    private TeacherView convertToDTO(Teacher teacher) {
        TeacherView dto = new TeacherView();
        dto.setId(teacher.getId());
        dto.setFullName(teacher.getFullName());
        dto.setContactNumber(teacher.getContactNumber());
        dto.setEmail(teacher.getEmail());
        dto.setAddress(teacher.getAddress());
        dto.setJoinDate(teacher.getJoinDate());
        dto.setMonthlySalary(teacher.getMonthlySalary());
        dto.setStatus(teacher.getStatus());
        return dto;
    }

    private static BigDecimal normalizeSalary(BigDecimal salary) {
        if (salary == null) {
            throw new RuntimeException("Monthly salary is required");
        }
        if (salary.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("Monthly salary must be 0 or greater");
        }
        return salary.setScale(2, RoundingMode.HALF_UP);
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
