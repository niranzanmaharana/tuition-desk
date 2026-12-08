package com.tuitiondesk.service;

import com.tuitiondesk.view.BatchView;
import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.entity.Batch;
import com.tuitiondesk.entity.Course;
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

import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
@Transactional
public class BatchService {

    private final BatchRepository batchRepository;
    private final CourseRepository courseRepository;
    private final TenantRepository tenantRepository;
    private final EntitlementService entitlementService;

    public BatchService(BatchRepository batchRepository,
                        CourseRepository courseRepository,
                        TenantRepository tenantRepository,
                        EntitlementService entitlementService) {
        this.batchRepository = batchRepository;
        this.courseRepository = courseRepository;
        this.tenantRepository = tenantRepository;
        this.entitlementService = entitlementService;
    }

    public BatchView createBatch(BatchView dto) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_BATCHES, true);
        Long tenantId = TenantContext.requireTenantId();
        Tenant tenant = requireTenant(tenantId);
        Course course = requireCourse(dto.getCourseId(), tenantId);
        String name = TextNormalizer.upperRequired(dto.getName(), "Batch name");
        ensureUniqueName(tenantId, course.getId(), name, null);
        validateDates(dto);
        String code = generateBatchCode(tenantId, course, name);

        Batch batch = toEntity(dto, name, code);
        batch.setTenant(tenant);
        batch.setCourse(course);
        return toDTO(batchRepository.save(batch));
    }

    public List<BatchView> getAllBatches() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_BATCHES, false);
        Long tenantId = TenantContext.requireTenantId();
        return batchRepository.findByTenantIdOrderByNameAsc(tenantId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public PageResponseView<BatchView> searchBatches(
            int page, int size, String name, String code, Long courseId, boolean includeInactive) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_BATCHES, false);
        Long tenantId = TenantContext.requireTenantId();
        int pageIndex = Math.max(page, 0);
        int pageSize = size > 0 ? Math.min(size, 100) : 20;

        Specification<Batch> spec = Specification
                .where(StatusEntitySpecs.<Batch>tenantId(tenantId))
                .and(StatusEntitySpecs.activeUnlessIncluded(includeInactive))
                .and(StatusEntitySpecs.nameContains(name))
                .and(StatusEntitySpecs.codeContains(code))
                .and(StatusEntitySpecs.courseIdEquals(courseId));

        Page<Batch> result = batchRepository.findAll(
                spec, PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.ASC, "name")));
        List<BatchView> content = result.getContent().stream().map(this::toDTO).collect(Collectors.toList());
        return PageResponseView.map(result, content);
    }

    public List<BatchView> getActiveBatches() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_BATCHES, false);
        Long tenantId = TenantContext.requireTenantId();
        return batchRepository.findByTenantIdAndStatusOrderByNameAsc(tenantId, "ACTIVE").stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public List<BatchView> getBatchesByCourse(Long courseId) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_BATCHES, false);
        Long tenantId = TenantContext.requireTenantId();
        requireCourse(courseId, tenantId);
        return batchRepository.findByTenantIdAndCourseIdOrderByNameAsc(tenantId, courseId).stream()
                .map(this::toDTO)
                .collect(Collectors.toList());
    }

    public BatchView getBatchById(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_BATCHES, false);
        return toDTO(requireBatch(id));
    }

    public BatchView updateBatch(Long id, BatchView dto) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_BATCHES, true);
        Long tenantId = TenantContext.requireTenantId();
        Batch existing = requireBatch(id);
        Course course = requireCourse(dto.getCourseId(), tenantId);
        String name = TextNormalizer.upperRequired(dto.getName(), "Batch name");
        ensureUniqueName(tenantId, course.getId(), name, id);
        validateDates(dto);

        existing.setCourse(course);
        existing.setName(name);
        if (existing.getCode() == null || existing.getCode().isBlank()) {
            existing.setCode(generateBatchCode(tenantId, course, name));
        }
        existing.setSchedule(TextNormalizer.upper(dto.getSchedule()));
        existing.setStartDate(dto.getStartDate());
        existing.setEndDate(dto.getEndDate());
        existing.setCapacity(dto.getCapacity());
        if (dto.getStatus() != null && !dto.getStatus().isBlank()) {
            existing.setStatus(dto.getStatus().trim().toUpperCase(Locale.ROOT));
        }

        return toDTO(batchRepository.save(existing));
    }

    public void deactivateBatch(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_BATCHES, true);
        Batch batch = requireBatch(id);
        batch.setStatus("INACTIVE");
        batchRepository.save(batch);
    }

    private void ensureUniqueName(Long tenantId, Long courseId, String name, Long excludeId) {
        boolean exists = excludeId == null
                ? batchRepository.existsByTenantIdAndCourseIdAndNameIgnoreCase(tenantId, courseId, name)
                : batchRepository.existsByTenantIdAndCourseIdAndNameIgnoreCaseAndIdNot(
                        tenantId, courseId, name, excludeId);
        if (exists) {
            throw new RuntimeException("A batch with this name already exists for the selected course");
        }
    }

    private String generateBatchCode(Long tenantId, Course course, String name) {
        String prefix = EntityCode.prefixFromName(name, "BAT");
        if (course.getCode() != null && !course.getCode().isBlank()) {
            // Prefer course-linked codes: CRS01B01, CRS01B02, …
            String coursePrefix = course.getCode().replaceAll("[^A-Z0-9]", "");
            if (!coursePrefix.isEmpty()) {
                prefix = coursePrefix + "B";
            }
        }
        List<String> existing = batchRepository.findCodesByTenantIdAndCourseId(tenantId, course.getId());
        String code = EntityCode.nextCode(prefix, existing);
        int guard = 0;
        while (batchRepository.existsByTenantIdAndCourseIdAndCodeIgnoreCase(
                tenantId, course.getId(), code) && guard < 1000) {
            existing.add(code);
            code = EntityCode.nextCode(prefix, existing);
            guard++;
        }
        return code;
    }

    private void validateDates(BatchView dto) {
        if (dto.getStartDate() != null && dto.getEndDate() != null
                && dto.getEndDate().isBefore(dto.getStartDate())) {
            throw new RuntimeException("End date cannot be before start date");
        }
        if (dto.getCapacity() != null && dto.getCapacity() < 1) {
            throw new RuntimeException("Capacity must be at least 1");
        }
    }

    private Batch requireBatch(Long id) {
        Long tenantId = TenantContext.requireTenantId();
        return batchRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new RuntimeException("Batch not found"));
    }

    private Course requireCourse(Long courseId, Long tenantId) {
        return courseRepository.findByIdAndTenantId(courseId, tenantId)
                .orElseThrow(() -> new RuntimeException("Course not found"));
    }

    private Tenant requireTenant(Long tenantId) {
        return tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found"));
    }

    private Batch toEntity(BatchView dto, String name, String code) {
        Batch batch = new Batch();
        batch.setName(name);
        batch.setCode(code);
        batch.setSchedule(TextNormalizer.upper(dto.getSchedule()));
        batch.setStartDate(dto.getStartDate());
        batch.setEndDate(dto.getEndDate());
        batch.setCapacity(dto.getCapacity());
        batch.setStatus(dto.getStatus() != null && !dto.getStatus().isBlank()
                ? dto.getStatus().trim().toUpperCase(Locale.ROOT)
                : "ACTIVE");
        return batch;
    }

    private BatchView toDTO(Batch batch) {
        BatchView dto = new BatchView();
        dto.setId(batch.getId());
        dto.setCourseId(batch.getCourse().getId());
        dto.setCourseName(batch.getCourse().getName());
        dto.setCourseCode(batch.getCourse().getCode());
        dto.setName(batch.getName());
        dto.setCode(batch.getCode());
        dto.setSchedule(batch.getSchedule());
        dto.setStartDate(batch.getStartDate());
        dto.setEndDate(batch.getEndDate());
        dto.setCapacity(batch.getCapacity());
        dto.setStatus(batch.getStatus());
        dto.setCreatedAt(batch.getCreatedAt());
        return dto;
    }
}
