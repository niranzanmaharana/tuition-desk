package com.tuitiondesk.service;

import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.view.StudentView;
import com.tuitiondesk.entity.Course;
import com.tuitiondesk.entity.Enrollment;
import com.tuitiondesk.entity.Student;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.repository.EnrollmentRepository;
import com.tuitiondesk.repository.StudentRepository;
import com.tuitiondesk.repository.TenantRepository;
import com.tuitiondesk.repository.spec.StudentSpecs;
import com.tuitiondesk.security.TenantContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Service
@Transactional
public class StudentService {

    private final StudentRepository studentRepository;
    private final TenantRepository tenantRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final StudentPhotoStorageService photoStorageService;
    private final EntitlementService entitlementService;
    private final InstituteCodeService instituteCodeService;

    public StudentService(
            StudentRepository studentRepository,
            TenantRepository tenantRepository,
            EnrollmentRepository enrollmentRepository,
            StudentPhotoStorageService photoStorageService,
            EntitlementService entitlementService,
            InstituteCodeService instituteCodeService) {
        this.studentRepository = studentRepository;
        this.tenantRepository = tenantRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.photoStorageService = photoStorageService;
        this.entitlementService = entitlementService;
        this.instituteCodeService = instituteCodeService;
    }

    public StudentView registerStudent(StudentView studentDTO) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STUDENT_REGISTER, true);
        Long tenantId = TenantContext.requireTenantId();
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found"));

        Student student = convertToEntity(studentDTO);
        student.setTenant(tenant);
        student.setCourse(null);
        if (student.getRegistrationDate() == null) {
            student.setRegistrationDate(LocalDate.now());
        }
        student.setRegistrationNumber(instituteCodeService.nextStudentRegistrationNumber(tenant));
        return convertToDTO(studentRepository.save(student));
    }

    /** Used by bulk upload so one failed row does not roll back successful rows. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public StudentView registerStudentIsolated(StudentView studentDTO) {
        return registerStudent(studentDTO);
    }

    public List<StudentView> getAllStudents() {
        entitlementService.requireAnyFeature(false,
                FeatureCodes.FEATURE_STUDENT_REGISTER,
                FeatureCodes.FEATURE_STUDENT_EDIT,
                FeatureCodes.FEATURE_FEE_RECORD);
        Long tenantId = TenantContext.requireTenantId();
        return studentRepository.findByTenantIdOrderByFullNameAsc(tenantId).stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public PageResponseView<StudentView> searchStudents(
            int page,
            int size,
            String name,
            Integer rollNumber,
            LocalDate joinedFrom,
            LocalDate joinedTo,
            String enrollmentStatus,
            boolean includeInactive) {
        entitlementService.requireAnyFeature(false,
                FeatureCodes.FEATURE_STUDENT_REGISTER,
                FeatureCodes.FEATURE_STUDENT_EDIT,
                FeatureCodes.FEATURE_FEE_RECORD);
        Long tenantId = TenantContext.requireTenantId();
        int pageIndex = Math.max(page, 0);
        int pageSize = size > 0 ? Math.min(size, 100) : 20;

        Specification<Student> spec = Specification
                .where(StudentSpecs.tenantId(tenantId))
                .and(StudentSpecs.activeUnlessIncluded(includeInactive))
                .and(StudentSpecs.nameContains(name))
                .and(StudentSpecs.rollNumberEquals(rollNumber))
                .and(StudentSpecs.joinedBetween(joinedFrom, joinedTo))
                .and(StudentSpecs.enrollmentStatus(enrollmentStatus));

        Page<Student> result = studentRepository.findAll(
                spec,
                PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.ASC, "fullName")));

        List<StudentView> content = result.getContent().stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
        return PageResponseView.map(result, content);
    }

    public List<StudentView> getUnenrolledStudents() {
        entitlementService.requireAnyFeature(false,
                FeatureCodes.FEATURE_STUDENT_REGISTER,
                FeatureCodes.FEATURE_STUDENT_EDIT,
                FeatureCodes.FEATURE_FEE_RECORD);
        Long tenantId = TenantContext.requireTenantId();
        return studentRepository.findByTenantIdAndStatus(tenantId, "ACTIVE").stream()
                .filter(student -> !enrollmentRepository.existsByTenantIdAndStudentIdAndStatus(
                        tenantId, student.getId(), "ACTIVE"))
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    public StudentView getStudentById(Long id) {
        entitlementService.requireAnyFeature(false,
                FeatureCodes.FEATURE_STUDENT_REGISTER,
                FeatureCodes.FEATURE_STUDENT_EDIT,
                FeatureCodes.FEATURE_FEE_RECORD);
        return convertToDTO(requireStudent(id));
    }

    public StudentView updateStudent(Long id, StudentView studentDTO) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STUDENT_EDIT, true);
        Student existingStudent = requireStudent(id);

        existingStudent.setFullName(studentDTO.getFullName());
        existingStudent.setDateOfBirth(studentDTO.getDateOfBirth());
        existingStudent.setGender(studentDTO.getGender());
        existingStudent.setParentName(studentDTO.getParentName());
        existingStudent.setContactNumber(studentDTO.getContactNumber());
        existingStudent.setEmail(studentDTO.getEmail());
        existingStudent.setAddress(studentDTO.getAddress());
        existingStudent.setClassGrade(studentDTO.getClassGrade());
        existingStudent.setStatus(studentDTO.getStatus());

        return convertToDTO(studentRepository.save(existingStudent));
    }

    public void deleteStudent(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STUDENT_EDIT, true);
        Student student = requireStudent(id);
        student.setStatus("INACTIVE");
        studentRepository.save(student);
    }

    public StudentView uploadPhoto(Long id, MultipartFile file) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STUDENT_PHOTO, true);
        Student student = requireStudent(id);
        photoStorageService.storePhoto(student, file);
        return convertToDTO(studentRepository.save(student));
    }

    public StudentView clearPhoto(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_STUDENT_PHOTO, true);
        Student student = requireStudent(id);
        photoStorageService.clearPhoto(student);
        return convertToDTO(studentRepository.save(student));
    }

    public List<StudentView> getActiveStudents() {
        entitlementService.requireAnyFeature(false,
                FeatureCodes.FEATURE_STUDENT_REGISTER,
                FeatureCodes.FEATURE_STUDENT_EDIT,
                FeatureCodes.FEATURE_FEE_RECORD);
        Long tenantId = TenantContext.requireTenantId();
        return studentRepository.findByTenantIdAndStatus(tenantId, "ACTIVE").stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    private Student requireStudent(Long id) {
        Long tenantId = TenantContext.requireTenantId();
        return studentRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new RuntimeException("Student not found"));
    }

    private Student convertToEntity(StudentView dto) {
        Student student = new Student();
        student.setFullName(dto.getFullName());
        student.setDateOfBirth(dto.getDateOfBirth());
        student.setGender(dto.getGender());
        student.setParentName(dto.getParentName());
        student.setContactNumber(dto.getContactNumber());
        student.setEmail(dto.getEmail());
        student.setAddress(dto.getAddress());
        student.setClassGrade(dto.getClassGrade());
        student.setRegistrationDate(dto.getRegistrationDate());
        student.setStatus(dto.getStatus() != null ? dto.getStatus() : "ACTIVE");
        return student;
    }

    private StudentView convertToDTO(Student student) {
        Long tenantId = student.getTenant() != null ? student.getTenant().getId() : TenantContext.requireTenantId();

        StudentView dto = new StudentView();
        dto.setId(student.getId());
        dto.setFullName(student.getFullName());
        dto.setRegistrationNumber(student.getRegistrationNumber());
        dto.setDateOfBirth(student.getDateOfBirth());
        dto.setGender(student.getGender());
        dto.setParentName(student.getParentName());
        dto.setContactNumber(student.getContactNumber());
        dto.setEmail(student.getEmail());
        dto.setAddress(student.getAddress());
        dto.setClassGrade(student.getClassGrade());
        dto.setRegistrationDate(student.getRegistrationDate());
        dto.setStatus(student.getStatus());
        dto.setHasPhoto(student.hasPhoto());
        dto.setPhotoUrl(photoStorageService.toPublicUrl(student.getPhotoPath()));

        enrollmentRepository.findFirstByTenantIdAndStudentIdAndStatusOrderByEnrolledDateDesc(
                        tenantId, student.getId(), "ACTIVE")
                .ifPresentOrElse(enrollment -> applyEnrollment(dto, enrollment), () -> {
                    Course course = student.getCourse();
                    if (course != null) {
                        dto.setCourseId(course.getId());
                        dto.setCourseName(course.getName());
                        dto.setCourseCode(course.getCode());
                        dto.setFeeType(course.getFeeType());
                        dto.setMonthlyFee(resolveMonthlyFee(course));
                    }
                    dto.setEnrolled(false);
                });

        return dto;
    }

    private void applyEnrollment(StudentView dto, Enrollment enrollment) {
        dto.setEnrolled(true);
        dto.setEnrollmentId(enrollment.getId());
        dto.setEnrolledDate(enrollment.getEnrolledDate());
        dto.setRollNumber(enrollment.getRollNumber());
        dto.setCourseId(enrollment.getCourse().getId());
        dto.setCourseName(enrollment.getCourse().getName());
        dto.setCourseCode(enrollment.getCourse().getCode());
        dto.setFeeType(enrollment.getCourse().getFeeType());
        dto.setMonthlyFee(resolveMonthlyFee(enrollment.getCourse()));
        dto.setBatchId(enrollment.getBatch().getId());
        dto.setBatchName(enrollment.getBatch().getName());
        dto.setBatchCode(enrollment.getBatch().getCode());
    }

    static BigDecimal resolveMonthlyFee(Course course) {
        if (course.getFeeAmount() == null) {
            throw new RuntimeException("Course fee amount is not configured");
        }
        if ("YEARLY".equalsIgnoreCase(course.getFeeType())) {
            return course.getFeeAmount().divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
        }
        return course.getFeeAmount().setScale(2, RoundingMode.HALF_UP);
    }
}
