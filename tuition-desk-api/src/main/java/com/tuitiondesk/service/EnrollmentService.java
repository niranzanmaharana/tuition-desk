package com.tuitiondesk.service;

import com.tuitiondesk.view.BulkEnrollmentFailureView;
import com.tuitiondesk.view.BulkEnrollmentRequestView;
import com.tuitiondesk.view.BulkEnrollmentResultView;
import com.tuitiondesk.view.EnrollmentView;
import com.tuitiondesk.entity.Batch;
import com.tuitiondesk.entity.Course;
import com.tuitiondesk.entity.Enrollment;
import com.tuitiondesk.entity.Student;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.repository.BatchRepository;
import com.tuitiondesk.repository.CourseRepository;
import com.tuitiondesk.repository.EnrollmentRepository;
import com.tuitiondesk.repository.StudentRepository;
import com.tuitiondesk.repository.TenantRepository;
import com.tuitiondesk.security.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class EnrollmentService {

    private final EnrollmentRepository enrollmentRepository;
    private final StudentRepository studentRepository;
    private final CourseRepository courseRepository;
    private final BatchRepository batchRepository;
    private final TenantRepository tenantRepository;
    private final EntitlementService entitlementService;

    public EnrollmentService(
            EnrollmentRepository enrollmentRepository,
            StudentRepository studentRepository,
            CourseRepository courseRepository,
            BatchRepository batchRepository,
            TenantRepository tenantRepository,
            EntitlementService entitlementService) {
        this.enrollmentRepository = enrollmentRepository;
        this.studentRepository = studentRepository;
        this.courseRepository = courseRepository;
        this.batchRepository = batchRepository;
        this.tenantRepository = tenantRepository;
        this.entitlementService = entitlementService;
    }

    public EnrollmentView enroll(EnrollmentView dto) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_ENROLLMENT, true);
        Long tenantId = TenantContext.requireTenantId();
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found"));

        Student student = studentRepository.findByIdAndTenantId(dto.getStudentId(), tenantId)
                .orElseThrow(() -> new RuntimeException("Student not found"));
        if (!"ACTIVE".equalsIgnoreCase(student.getStatus())) {
            throw new RuntimeException("Only active students can be enrolled");
        }

        Course course = courseRepository.findByIdAndTenantId(dto.getCourseId(), tenantId)
                .orElseThrow(() -> new RuntimeException("Course not found"));
        if (!"ACTIVE".equalsIgnoreCase(course.getStatus())) {
            throw new RuntimeException("Course is not active");
        }

        Batch batch = batchRepository.findByIdAndTenantId(dto.getBatchId(), tenantId)
                .orElseThrow(() -> new RuntimeException("Batch not found"));
        if (!"ACTIVE".equalsIgnoreCase(batch.getStatus())) {
            throw new RuntimeException("Batch is not active");
        }
        if (!batch.getCourse().getId().equals(course.getId())) {
            throw new RuntimeException("Selected batch does not belong to the selected course");
        }

        if (enrollmentRepository.existsByTenantIdAndStudentIdAndBatchId(tenantId, student.getId(), batch.getId())) {
            throw new RuntimeException("Student is already enrolled in this batch");
        }

        Enrollment enrollment = new Enrollment();
        enrollment.setTenant(tenant);
        enrollment.setStudent(student);
        enrollment.setCourse(course);
        enrollment.setBatch(batch);
        enrollment.setRollNumber(nextRollNumber(batch.getId()));
        enrollment.setEnrolledDate(dto.getEnrolledDate() != null ? dto.getEnrolledDate() : LocalDate.now());
        enrollment.setStatus("ACTIVE");

        // Keep student.course in sync for fee allocation
        student.setCourse(course);
        studentRepository.save(student);

        return convertToDTO(enrollmentRepository.save(enrollment));
    }

    public BulkEnrollmentResultView bulkEnroll(BulkEnrollmentRequestView request) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_ENROLLMENT_BULK, true);
        Long tenantId = TenantContext.requireTenantId();
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found"));

        if (request.getStudentIds() == null || request.getStudentIds().isEmpty()) {
            throw new RuntimeException("At least one student is required");
        }

        Course course = courseRepository.findByIdAndTenantId(request.getCourseId(), tenantId)
                .orElseThrow(() -> new RuntimeException("Course not found"));
        if (!"ACTIVE".equalsIgnoreCase(course.getStatus())) {
            throw new RuntimeException("Course is not active");
        }

        Batch batch = batchRepository.findByIdAndTenantId(request.getBatchId(), tenantId)
                .orElseThrow(() -> new RuntimeException("Batch not found"));
        if (!"ACTIVE".equalsIgnoreCase(batch.getStatus())) {
            throw new RuntimeException("Batch is not active");
        }
        if (!batch.getCourse().getId().equals(course.getId())) {
            throw new RuntimeException("Selected batch does not belong to the selected course");
        }

        Set<Long> uniqueIds = new LinkedHashSet<>(request.getStudentIds());
        long activeCount = enrollmentRepository.countByTenantIdAndBatchIdAndStatus(
                tenantId, batch.getId(), "ACTIVE");
        if (batch.getCapacity() != null && activeCount + uniqueIds.size() > batch.getCapacity()) {
            throw new RuntimeException(
                    "Batch capacity is " + batch.getCapacity()
                            + ". Currently enrolled: " + activeCount
                            + ". Cannot add " + uniqueIds.size() + " more students.");
        }

        LocalDate enrolledDate = request.getEnrolledDate() != null ? request.getEnrolledDate() : LocalDate.now();
        BulkEnrollmentResultView result = new BulkEnrollmentResultView();
        List<EnrollmentView> enrolled = new ArrayList<>();
        List<BulkEnrollmentFailureView> failures = new ArrayList<>();

        for (Long studentId : uniqueIds) {
            try {
                Student student = studentRepository.findByIdAndTenantId(studentId, tenantId)
                        .orElseThrow(() -> new RuntimeException("Student not found"));
                if (!"ACTIVE".equalsIgnoreCase(student.getStatus())) {
                    throw new RuntimeException("Only active students can be enrolled");
                }
                if (enrollmentRepository.existsByTenantIdAndStudentIdAndBatchId(
                        tenantId, student.getId(), batch.getId())) {
                    throw new RuntimeException("Student is already enrolled in this batch");
                }

                Enrollment enrollment = new Enrollment();
                enrollment.setTenant(tenant);
                enrollment.setStudent(student);
                enrollment.setCourse(course);
                enrollment.setBatch(batch);
                enrollment.setRollNumber(nextRollNumber(batch.getId()));
                enrollment.setEnrolledDate(enrolledDate);
                enrollment.setStatus("ACTIVE");

                student.setCourse(course);
                studentRepository.save(student);

                enrolled.add(convertToDTO(enrollmentRepository.save(enrollment)));
            } catch (RuntimeException ex) {
                String name = studentRepository.findByIdAndTenantId(studentId, tenantId)
                        .map(Student::getFullName)
                        .orElse(null);
                failures.add(new BulkEnrollmentFailureView(studentId, name, ex.getMessage()));
            }
        }

        result.setEnrolled(enrolled);
        result.setFailures(failures);
        return result;
    }

    public List<EnrollmentView> getAllEnrollments() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_ENROLLMENT, false);
        Long tenantId = TenantContext.requireTenantId();
        return enrollmentRepository.findByTenantIdOrderByEnrolledDateDesc(tenantId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public List<EnrollmentView> getEnrollmentsByStudent(Long studentId) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_ENROLLMENT, false);
        Long tenantId = TenantContext.requireTenantId();
        studentRepository.findByIdAndTenantId(studentId, tenantId)
                .orElseThrow(() -> new RuntimeException("Student not found"));
        return enrollmentRepository.findByTenantIdAndStudentIdOrderByEnrolledDateDesc(tenantId, studentId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public List<EnrollmentView> getEnrollmentsByBatch(Long batchId) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_ENROLLMENT, false);
        Long tenantId = TenantContext.requireTenantId();
        batchRepository.findByIdAndTenantId(batchId, tenantId)
                .orElseThrow(() -> new RuntimeException("Batch not found"));
        return enrollmentRepository
                .findByTenantIdAndBatchIdOrderByRollNumberAscEnrolledDateAsc(tenantId, batchId)
                .stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public EnrollmentView getEnrollmentById(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_ENROLLMENT, false);
        return convertToDTO(requireEnrollment(id));
    }

    public EnrollmentView updateEnrollment(Long id, EnrollmentView dto) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_ENROLLMENT, true);
        Long tenantId = TenantContext.requireTenantId();
        Enrollment enrollment = requireEnrollment(id);

        Course course = courseRepository.findByIdAndTenantId(dto.getCourseId(), tenantId)
                .orElseThrow(() -> new RuntimeException("Course not found"));
        Batch batch = batchRepository.findByIdAndTenantId(dto.getBatchId(), tenantId)
                .orElseThrow(() -> new RuntimeException("Batch not found"));
        if (!batch.getCourse().getId().equals(course.getId())) {
            throw new RuntimeException("Selected batch does not belong to the selected course");
        }

        boolean batchChanged = !enrollment.getBatch().getId().equals(batch.getId());
        if (batchChanged
                && enrollmentRepository.existsByTenantIdAndStudentIdAndBatchId(
                tenantId, enrollment.getStudent().getId(), batch.getId())) {
            throw new RuntimeException("Student is already enrolled in this batch");
        }

        enrollment.setCourse(course);
        enrollment.setBatch(batch);
        if (batchChanged || enrollment.getRollNumber() == null) {
            enrollment.setRollNumber(nextRollNumber(batch.getId()));
        }
        if (dto.getEnrolledDate() != null) {
            enrollment.setEnrolledDate(dto.getEnrolledDate());
        }
        if (dto.getStatus() != null) {
            enrollment.setStatus(dto.getStatus());
        }

        if ("ACTIVE".equalsIgnoreCase(enrollment.getStatus())) {
            Student student = enrollment.getStudent();
            student.setCourse(course);
            studentRepository.save(student);
        }

        return convertToDTO(enrollmentRepository.save(enrollment));
    }

    public void deactivateEnrollment(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_ENROLLMENT, true);
        Enrollment enrollment = requireEnrollment(id);
        enrollment.setStatus("INACTIVE");
        enrollmentRepository.save(enrollment);

        Long tenantId = TenantContext.requireTenantId();
        Student student = enrollment.getStudent();
        enrollmentRepository.findFirstByTenantIdAndStudentIdAndStatusOrderByEnrolledDateDesc(
                        tenantId, student.getId(), "ACTIVE")
                .ifPresentOrElse(
                        active -> {
                            student.setCourse(active.getCourse());
                            studentRepository.save(student);
                        },
                        () -> {
                            student.setCourse(null);
                            studentRepository.save(student);
                        });
    }

    private Enrollment requireEnrollment(Long id) {
        Long tenantId = TenantContext.requireTenantId();
        return enrollmentRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new RuntimeException("Enrollment not found"));
    }

    private int nextRollNumber(Long batchId) {
        Integer max = enrollmentRepository.findMaxRollNumberByBatchId(batchId);
        return (max != null ? max : 0) + 1;
    }

    private EnrollmentView convertToDTO(Enrollment enrollment) {
        EnrollmentView dto = new EnrollmentView();
        dto.setId(enrollment.getId());
        dto.setStudentId(enrollment.getStudent().getId());
        dto.setStudentName(enrollment.getStudent().getFullName());
        dto.setCourseId(enrollment.getCourse().getId());
        dto.setCourseName(enrollment.getCourse().getName());
        dto.setCourseCode(enrollment.getCourse().getCode());
        dto.setBatchId(enrollment.getBatch().getId());
        dto.setBatchName(enrollment.getBatch().getName());
        dto.setBatchCode(enrollment.getBatch().getCode());
        dto.setRollNumber(enrollment.getRollNumber());
        dto.setFeeType(enrollment.getCourse().getFeeType());
        dto.setMonthlyFee(StudentService.resolveMonthlyFee(enrollment.getCourse()));
        dto.setEnrolledDate(enrollment.getEnrolledDate());
        dto.setStatus(enrollment.getStatus());
        dto.setCreatedAt(enrollment.getCreatedAt());
        return dto;
    }
}
