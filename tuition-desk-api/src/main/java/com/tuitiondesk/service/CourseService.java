package com.tuitiondesk.service;

import com.tuitiondesk.view.CourseView;
import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.view.SubjectView;
import com.tuitiondesk.entity.Course;
import com.tuitiondesk.entity.Subject;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.repository.BatchRepository;
import com.tuitiondesk.repository.CourseRepository;
import com.tuitiondesk.repository.TenantRepository;
import com.tuitiondesk.repository.spec.StatusEntitySpecs;
import com.tuitiondesk.security.TenantContext;
import com.tuitiondesk.util.EntityCode;
import com.tuitiondesk.util.TextNormalizer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@Transactional
public class CourseService {

    private final CourseRepository courseRepository;
    private final BatchRepository batchRepository;
    private final TenantRepository tenantRepository;
    private final SubjectService subjectService;
    private final EntitlementService entitlementService;

    public CourseService(CourseRepository courseRepository,
                         BatchRepository batchRepository,
                         TenantRepository tenantRepository,
                         SubjectService subjectService,
                         EntitlementService entitlementService) {
        this.courseRepository = courseRepository;
        this.batchRepository = batchRepository;
        this.tenantRepository = tenantRepository;
        this.subjectService = subjectService;
        this.entitlementService = entitlementService;
    }

    public CourseView createCourse(CourseView dto) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_COURSES, true);
        Long tenantId = TenantContext.requireTenantId();
        Tenant tenant = requireTenant(tenantId);
        validateFeeType(dto.getFeeType());
        String name = TextNormalizer.upperRequired(dto.getName(), "Course name");
        ensureUniqueName(tenantId, name, null);
        String code = generateCourseCode(tenantId, name);

        Course course = toEntity(dto, name, code);
        course.setTenant(tenant);
        course.setSubjects(new HashSet<>(subjectService.resolveSubjects(dto.getSubjectIds())));
        return toDTO(courseRepository.save(course), tenantId);
    }

    public List<CourseView> getAllCourses() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_COURSES, false);
        Long tenantId = TenantContext.requireTenantId();
        return courseRepository.findByTenantIdOrderByNameAsc(tenantId).stream()
                .map(course -> toDTO(course, tenantId))
                .collect(Collectors.toList());
    }

    public PageResponseView<CourseView> searchCourses(
            int page, int size, String name, String code, boolean includeInactive) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_COURSES, false);
        Long tenantId = TenantContext.requireTenantId();
        int pageIndex = Math.max(page, 0);
        int pageSize = size > 0 ? Math.min(size, 100) : 20;

        Specification<Course> spec = Specification
                .where(StatusEntitySpecs.<Course>tenantId(tenantId))
                .and(StatusEntitySpecs.activeUnlessIncluded(includeInactive))
                .and(StatusEntitySpecs.nameContains(name))
                .and(StatusEntitySpecs.codeContains(code));

        Page<Course> result = courseRepository.findAll(
                spec, PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.ASC, "name")));
        List<CourseView> content = result.getContent().stream()
                .map(course -> toDTO(course, tenantId))
                .collect(Collectors.toList());
        return PageResponseView.map(result, content);
    }

    public List<CourseView> getActiveCourses() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_COURSES, false);
        Long tenantId = TenantContext.requireTenantId();
        return courseRepository.findByTenantIdAndStatusOrderByNameAsc(tenantId, "ACTIVE").stream()
                .map(course -> toDTO(course, tenantId))
                .collect(Collectors.toList());
    }

    public CourseView getCourseById(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_COURSES, false);
        Long tenantId = TenantContext.requireTenantId();
        return toDTO(requireCourse(id, tenantId), tenantId);
    }

    public CourseView updateCourse(Long id, CourseView dto) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_COURSES, true);
        Long tenantId = TenantContext.requireTenantId();
        Course existing = requireCourse(id, tenantId);
        validateFeeType(dto.getFeeType());
        String name = TextNormalizer.upperRequired(dto.getName(), "Course name");
        ensureUniqueName(tenantId, name, id);

        existing.setName(name);
        if (existing.getCode() == null || existing.getCode().isBlank()) {
            existing.setCode(generateCourseCode(tenantId, name));
        }
        existing.setDescription(TextNormalizer.upper(dto.getDescription()));
        existing.setClassGrade(TextNormalizer.upper(dto.getClassGrade()));
        existing.setFeeType(dto.getFeeType().trim().toUpperCase(Locale.ROOT));
        existing.setFeeAmount(dto.getFeeAmount());
        existing.setDurationMonths(dto.getDurationMonths());
        existing.setSubjects(new HashSet<>(subjectService.resolveSubjects(dto.getSubjectIds())));
        if (dto.getStatus() != null && !dto.getStatus().isBlank()) {
            existing.setStatus(dto.getStatus().trim().toUpperCase(Locale.ROOT));
        }

        return toDTO(courseRepository.save(existing), tenantId);
    }

    public void deactivateCourse(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_COURSES, true);
        Long tenantId = TenantContext.requireTenantId();
        Course course = requireCourse(id, tenantId);
        course.setStatus("INACTIVE");
        courseRepository.save(course);
    }

    private void ensureUniqueName(Long tenantId, String name, Long excludeId) {
        boolean exists = excludeId == null
                ? courseRepository.existsByTenantIdAndNameIgnoreCase(tenantId, name)
                : courseRepository.existsByTenantIdAndNameIgnoreCaseAndIdNot(tenantId, name, excludeId);
        if (exists) {
            throw new RuntimeException("A course with this name already exists");
        }
    }

    private String generateCourseCode(Long tenantId, String name) {
        String prefix = EntityCode.prefixFromName(name, "CRS");
        List<String> existing = courseRepository.findCodesByTenantId(tenantId);
        String code = EntityCode.nextCode(prefix, existing);
        int guard = 0;
        while (courseRepository.existsByTenantIdAndCodeIgnoreCase(tenantId, code) && guard < 1000) {
            existing.add(code);
            code = EntityCode.nextCode(prefix, existing);
            guard++;
        }
        return code;
    }

    private void validateFeeType(String feeType) {
        if (feeType == null || (!feeType.equalsIgnoreCase("MONTHLY") && !feeType.equalsIgnoreCase("YEARLY"))) {
            throw new RuntimeException("Fee type must be MONTHLY or YEARLY");
        }
    }

    private Course requireCourse(Long id, Long tenantId) {
        return courseRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new RuntimeException("Course not found"));
    }

    private Tenant requireTenant(Long tenantId) {
        return tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found"));
    }

    private Course toEntity(CourseView dto, String name, String code) {
        Course course = new Course();
        course.setName(name);
        course.setCode(code);
        course.setDescription(TextNormalizer.upper(dto.getDescription()));
        course.setClassGrade(TextNormalizer.upper(dto.getClassGrade()));
        course.setFeeType(dto.getFeeType().trim().toUpperCase(Locale.ROOT));
        course.setFeeAmount(dto.getFeeAmount());
        course.setDurationMonths(dto.getDurationMonths());
        course.setStatus(dto.getStatus() != null && !dto.getStatus().isBlank()
                ? dto.getStatus().trim().toUpperCase(Locale.ROOT)
                : "ACTIVE");
        return course;
    }

    private CourseView toDTO(Course course, Long tenantId) {
        CourseView dto = new CourseView();
        dto.setId(course.getId());
        dto.setName(course.getName());
        dto.setCode(course.getCode());
        dto.setDescription(course.getDescription());
        dto.setClassGrade(course.getClassGrade());
        dto.setFeeType(course.getFeeType());
        dto.setFeeAmount(course.getFeeAmount());
        dto.setDurationMonths(course.getDurationMonths());
        dto.setStatus(course.getStatus());
        dto.setCreatedAt(course.getCreatedAt());
        dto.setBatchCount(batchRepository.countByCourseIdAndTenantId(course.getId(), tenantId));

        List<SubjectView> subjects = course.getSubjects().stream()
                .sorted(Comparator.comparing(Subject::getName, String.CASE_INSENSITIVE_ORDER))
                .map(subject -> new SubjectView(subject.getId(), subject.getName()))
                .collect(Collectors.toList());
        dto.setSubjects(subjects);
        dto.setSubjectIds(subjects.stream().map(SubjectView::getId).collect(Collectors.toList()));
        return dto;
    }
}
