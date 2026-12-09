package com.tuitiondesk.service;

import com.tuitiondesk.view.FeePaymentView;
import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.view.PaymentAllocationResponseView;
import com.tuitiondesk.entity.Batch;
import com.tuitiondesk.entity.Course;
import com.tuitiondesk.entity.Enrollment;
import com.tuitiondesk.entity.FeePayment;
import com.tuitiondesk.entity.Student;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.repository.EnrollmentRepository;
import com.tuitiondesk.repository.FeePaymentRepository;
import com.tuitiondesk.repository.StudentRepository;
import com.tuitiondesk.repository.TenantRepository;
import com.tuitiondesk.repository.spec.FeePaymentSpecs;
import com.tuitiondesk.security.TenantContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@Transactional
public class FeePaymentService {

    private final FeePaymentRepository feePaymentRepository;
    private final StudentRepository studentRepository;
    private final TenantRepository tenantRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final EntitlementService entitlementService;

    public FeePaymentService(
            FeePaymentRepository feePaymentRepository,
            StudentRepository studentRepository,
            TenantRepository tenantRepository,
            EnrollmentRepository enrollmentRepository,
            EntitlementService entitlementService) {
        this.feePaymentRepository = feePaymentRepository;
        this.studentRepository = studentRepository;
        this.tenantRepository = tenantRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.entitlementService = entitlementService;
    }

    public PaymentAllocationResponseView getAllocationInfo(Long studentId, BigDecimal amount) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_FEE_RECORD, false);
        Long tenantId = TenantContext.requireTenantId();
        Student student = studentRepository.findByIdAndTenantId(studentId, tenantId)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        Enrollment enrollment = requireEnrollment(student);
        Course course = enrollment.getCourse();
        BigDecimal monthlyFee = StudentService.resolveMonthlyFee(course);
        Map<String, BigDecimal> paidByMonth = sumPaidByMonth(tenantId, studentId);
        YearMonth feeStart = resolveFeeStartMonth(student, enrollment);
        YearMonth openMonth = resolveOpenMonth(feeStart, monthlyFee, paidByMonth);
        BigDecimal alreadyPaid = paidByMonth.getOrDefault(formatMonth(openMonth), BigDecimal.ZERO);
        BigDecimal openRemaining = monthlyFee.subtract(alreadyPaid).max(BigDecimal.ZERO);

        String lastFullyPaid = findLastFullyPaidMonth(feeStart, monthlyFee, paidByMonth);

        PaymentAllocationResponseView info = new PaymentAllocationResponseView();
        info.setStudentId(student.getId());
        info.setStudentName(student.getFullName());
        info.setCourseId(course.getId());
        info.setCourseName(course.getName());
        info.setFeeType(course.getFeeType());
        info.setMonthlyFee(monthlyFee);
        info.setLastPaidMonth(lastFullyPaid);
        info.setNextPaymentMonth(formatMonth(openMonth));
        info.setOpenMonthRemaining(openRemaining);

        if (amount != null && amount.compareTo(BigDecimal.ZERO) > 0 && amount.compareTo(openRemaining) <= 0) {
            info.setPreviewMonths(List.of(formatMonth(openMonth)));
        }
        return info;
    }

    public List<FeePaymentView> recordPayment(FeePaymentView feePaymentDTO) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_FEE_RECORD, true);
        Long tenantId = TenantContext.requireTenantId();
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found"));

        if (feePaymentDTO.getStudentId() == null) {
            throw new RuntimeException("Student is required");
        }
        if (feePaymentDTO.getAmountPaid() == null || feePaymentDTO.getAmountPaid().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Amount paid must be greater than zero");
        }

        Student student = studentRepository.findByIdAndTenantId(feePaymentDTO.getStudentId(), tenantId)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        Enrollment enrollment = requireEnrollment(student);
        Course course = enrollment.getCourse();
        BigDecimal monthlyFee = StudentService.resolveMonthlyFee(course);
        if (monthlyFee.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Course monthly fee must be greater than zero");
        }

        Map<String, BigDecimal> paidByMonth = sumPaidByMonth(tenantId, student.getId());
        YearMonth feeStart = resolveFeeStartMonth(student, enrollment);
        YearMonth openMonth = resolveOpenMonth(feeStart, monthlyFee, paidByMonth);
        String monthKey = formatMonth(openMonth);
        BigDecimal alreadyPaid = paidByMonth.getOrDefault(monthKey, BigDecimal.ZERO);
        BigDecimal remainingDue = monthlyFee.subtract(alreadyPaid).max(BigDecimal.ZERO);
        if (remainingDue.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("No open fee month available to record against");
        }

        BigDecimal amount = feePaymentDTO.getAmountPaid().setScale(2, RoundingMode.HALF_UP);
        rejectIfExceedsRemaining(amount, remainingDue, monthKey, "fee");

        LocalDate paymentDate = feePaymentDTO.getPaymentDate() != null ? feePaymentDTO.getPaymentDate() : LocalDate.now();
        String method = feePaymentDTO.getPaymentMethod() != null ? feePaymentDTO.getPaymentMethod() : "CASH";

        FeePayment payment = new FeePayment();
        payment.setTenant(tenant);
        payment.setStudent(student);
        payment.setAmountPaid(amount);
        payment.setPaymentDate(paymentDate);
        payment.setPaymentMonth(monthKey);
        payment.setPaymentYear(openMonth.getYear());
        payment.setPaymentMethod(method);
        payment.setNotes(feePaymentDTO.getNotes());
        payment.setReceiptNumber(generateReceiptNumber(tenantId, payment));

        return List.of(convertToDTO(feePaymentRepository.save(payment)));
    }

    public List<FeePaymentView> getAllPayments() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_FEE_RECORD, false);
        Long tenantId = TenantContext.requireTenantId();
        List<FeePayment> payments = feePaymentRepository.findByTenantIdOrderByPaymentDateDesc(tenantId);
        return payments.stream()
                .map(payment -> convertToDTO(payment, deletableReceiptByStudent(payments)))
                .collect(Collectors.toList());
    }

    public PageResponseView<FeePaymentView> searchPayments(
            int page,
            int size,
            String studentName,
            String receiptNumber,
            String paymentMonth,
            LocalDate paidFrom,
            LocalDate paidTo) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_FEE_RECORD, false);
        Long tenantId = TenantContext.requireTenantId();
        int pageIndex = Math.max(page, 0);
        int pageSize = size > 0 ? Math.min(size, 100) : 20;

        Specification<FeePayment> spec = Specification
                .where(FeePaymentSpecs.tenantId(tenantId))
                .and(FeePaymentSpecs.studentNameContains(studentName))
                .and(FeePaymentSpecs.receiptContains(receiptNumber))
                .and(FeePaymentSpecs.paymentMonthEquals(paymentMonth))
                .and(FeePaymentSpecs.paymentDateBetween(paidFrom, paidTo));

        Page<FeePayment> result = feePaymentRepository.findAll(
                spec,
                PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.DESC, "paymentDate")));

        Map<Long, Long> deletableByStudent = new HashMap<>();
        for (FeePayment payment : result.getContent()) {
            Long studentId = payment.getStudent().getId();
            deletableByStudent.computeIfAbsent(
                    studentId,
                    id -> findDeletableReceiptId(tenantId, id));
        }

        List<FeePaymentView> content = result.getContent().stream()
                .map(payment -> convertToDTO(payment, deletableByStudent))
                .collect(Collectors.toList());
        return PageResponseView.map(result, content);
    }

    public List<FeePaymentView> getPaymentsByStudentId(Long studentId) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_FEE_RECORD, false);
        Long tenantId = TenantContext.requireTenantId();
        studentRepository.findByIdAndTenantId(studentId, tenantId)
                .orElseThrow(() -> new RuntimeException("Student not found"));
        List<FeePayment> payments = feePaymentRepository.findByTenantIdAndStudentId(tenantId, studentId);
        return payments.stream()
                .map(payment -> convertToDTO(payment, deletableReceiptByStudent(payments)))
                .collect(Collectors.toList());
    }

    public FeePaymentView getPaymentById(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_FEE_RECORD, false);
        return convertToDTO(requirePayment(id));
    }

    public FeePaymentView updatePayment(Long id, FeePaymentView feePaymentDTO) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_FEE_EDIT, true);
        FeePayment existingPayment = requirePayment(id);
        Long tenantId = TenantContext.requireTenantId();
        Long studentId = existingPayment.getStudent().getId();
        Long editableId = findDeletableReceiptId(tenantId, studentId);
        if (editableId == null || !editableId.equals(existingPayment.getId())) {
            throw new RuntimeException(
                    "Only the newest receipt for the latest payment month can be edited so the payment sequence stays continuous.");
        }
        if (feePaymentDTO.getAmountPaid() == null || feePaymentDTO.getAmountPaid().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Amount paid must be greater than zero");
        }

        Enrollment enrollment = requireEnrollment(existingPayment.getStudent());
        BigDecimal monthlyFee = StudentService.resolveMonthlyFee(enrollment.getCourse());
        String monthKey = existingPayment.getPaymentMonth();
        BigDecimal otherPaid = feePaymentRepository
                .findAllByTenantIdAndStudentIdAndPaymentMonth(tenantId, studentId, monthKey)
                .stream()
                .filter(payment -> !payment.getId().equals(existingPayment.getId()))
                .map(FeePayment::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal maxAllowed = monthlyFee.subtract(otherPaid).max(BigDecimal.ZERO);
        BigDecimal amount = feePaymentDTO.getAmountPaid().setScale(2, RoundingMode.HALF_UP);
        rejectIfExceedsRemaining(amount, maxAllowed, monthKey, "fee");

        existingPayment.setAmountPaid(amount);
        if (feePaymentDTO.getPaymentDate() != null) {
            existingPayment.setPaymentDate(feePaymentDTO.getPaymentDate());
        }
        if (feePaymentDTO.getPaymentMethod() != null && !feePaymentDTO.getPaymentMethod().isBlank()) {
            existingPayment.setPaymentMethod(feePaymentDTO.getPaymentMethod());
        }
        existingPayment.setNotes(feePaymentDTO.getNotes());

        return convertToDTO(feePaymentRepository.save(existingPayment));
    }

    public void deletePayment(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_FEE_EDIT, true);
        FeePayment payment = requirePayment(id);
        Long tenantId = TenantContext.requireTenantId();
        Long studentId = payment.getStudent().getId();
        Long deletableId = findDeletableReceiptId(tenantId, studentId);

        if (deletableId == null || !deletableId.equals(payment.getId())) {
            throw new RuntimeException(
                    "Only the newest receipt for the latest payment month can be deleted so the payment sequence stays continuous.");
        }

        feePaymentRepository.delete(payment);
    }

    private Enrollment requireEnrollment(Student student) {
        Long tenantId = TenantContext.requireTenantId();
        return enrollmentRepository
                .findFirstByTenantIdAndStudentIdAndStatusOrderByEnrolledDateDesc(
                        tenantId, student.getId(), "ACTIVE")
                .orElseThrow(() -> new RuntimeException(
                        "Student is not enrolled in a course. Enroll the student first."));
    }

    /** Same rule as payment sheet: max(joining month, batch start month). */
    private YearMonth resolveFeeStartMonth(Student student, Enrollment enrollment) {
        YearMonth joining = enrollment.getEnrolledDate() != null
                ? YearMonth.from(enrollment.getEnrolledDate())
                : null;
        Batch batch = enrollment.getBatch();
        YearMonth batchStart = batch != null && batch.getStartDate() != null
                ? YearMonth.from(batch.getStartDate())
                : null;
        YearMonth start = latestMonth(joining, batchStart);
        if (start != null) {
            return start;
        }
        if (student.getRegistrationDate() != null) {
            return YearMonth.from(student.getRegistrationDate());
        }
        return YearMonth.now();
    }

    private YearMonth latestMonth(YearMonth a, YearMonth b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return a.isAfter(b) ? a : b;
    }

    private Map<String, BigDecimal> sumPaidByMonth(Long tenantId, Long studentId) {
        List<FeePayment> payments = feePaymentRepository.findByTenantIdAndStudentId(tenantId, studentId);
        Map<String, BigDecimal> sums = new HashMap<>();
        for (FeePayment payment : payments) {
            if (payment.getPaymentMonth() == null || payment.getAmountPaid() == null) {
                continue;
            }
            sums.merge(payment.getPaymentMonth(), payment.getAmountPaid(), BigDecimal::add);
        }
        return sums;
    }

    /**
     * First month from fee start whose paid sum is still below monthly fee.
     * If every month up to the last paid is full, returns the month after the last fully paid month.
     */
    private YearMonth resolveOpenMonth(
            YearMonth feeStart,
            BigDecimal monthlyFee,
            Map<String, BigDecimal> paidByMonth) {
        if (paidByMonth.isEmpty()) {
            return feeStart;
        }

        YearMonth lastPaidMonth = paidByMonth.keySet().stream()
                .map(YearMonth::parse)
                .max(Comparator.naturalOrder())
                .orElse(feeStart);

        YearMonth cursor = feeStart;
        // Scan from fee start through last paid month (and one more if all full)
        while (!cursor.isAfter(lastPaidMonth)) {
            BigDecimal paid = paidByMonth.getOrDefault(formatMonth(cursor), BigDecimal.ZERO);
            if (paid.compareTo(monthlyFee) < 0) {
                return cursor;
            }
            cursor = cursor.plusMonths(1);
        }
        return cursor;
    }

    private String findLastFullyPaidMonth(
            YearMonth feeStart,
            BigDecimal monthlyFee,
            Map<String, BigDecimal> paidByMonth) {
        String last = null;
        if (paidByMonth.isEmpty()) {
            return null;
        }
        YearMonth lastPaidMonth = paidByMonth.keySet().stream()
                .map(YearMonth::parse)
                .max(Comparator.naturalOrder())
                .orElse(feeStart);
        YearMonth cursor = feeStart;
        while (!cursor.isAfter(lastPaidMonth)) {
            BigDecimal paid = paidByMonth.getOrDefault(formatMonth(cursor), BigDecimal.ZERO);
            if (paid.compareTo(monthlyFee) >= 0) {
                last = formatMonth(cursor);
            }
            cursor = cursor.plusMonths(1);
        }
        return last;
    }

    private void rejectIfExceedsRemaining(
            BigDecimal amount,
            BigDecimal remainingDue,
            String monthKey,
            String kind) {
        if (amount.compareTo(remainingDue) <= 0) {
            return;
        }
        throw new RuntimeException(
                "Amount cannot exceed ₹" + remainingDue.setScale(2, RoundingMode.HALF_UP).toPlainString()
                        + " still due for " + monthKey
                        + ". Record this month's " + kind + " first, then record the next month separately.");
    }

    private String formatMonth(YearMonth month) {
        return month.toString();
    }

    private FeePayment requirePayment(Long id) {
        Long tenantId = TenantContext.requireTenantId();
        return feePaymentRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new RuntimeException("Payment not found"));
    }

    private Long findDeletableReceiptId(Long tenantId, Long studentId) {
        String latestMonth = feePaymentRepository.findLatestPaymentMonth(tenantId, studentId).orElse(null);
        if (latestMonth == null) {
            return null;
        }
        List<FeePayment> inMonth = feePaymentRepository
                .findAllByTenantIdAndStudentIdAndPaymentMonth(tenantId, studentId, latestMonth);
        return inMonth.stream()
                .map(FeePayment::getId)
                .max(Comparator.naturalOrder())
                .orElse(null);
    }

    private Map<Long, Long> deletableReceiptByStudent(List<FeePayment> payments) {
        Map<Long, TreeMap<String, Long>> latestReceiptByStudentMonth = new HashMap<>();
        for (FeePayment payment : payments) {
            if (payment.getPaymentMonth() == null || payment.getStudent() == null || payment.getId() == null) {
                continue;
            }
            Long studentId = payment.getStudent().getId();
            latestReceiptByStudentMonth
                    .computeIfAbsent(studentId, id -> new TreeMap<>())
                    .merge(payment.getPaymentMonth(), payment.getId(), Math::max);
        }
        Map<Long, Long> deletable = new HashMap<>();
        for (Map.Entry<Long, TreeMap<String, Long>> entry : latestReceiptByStudentMonth.entrySet()) {
            Map.Entry<String, Long> lastMonth = entry.getValue().lastEntry();
            if (lastMonth != null) {
                deletable.put(entry.getKey(), lastMonth.getValue());
            }
        }
        return deletable;
    }

    private String generateReceiptNumber(Long tenantId, FeePayment payment) {
        String year = String.valueOf(payment.getPaymentYear() != null
                ? payment.getPaymentYear() : LocalDate.now().getYear());
        long count = feePaymentRepository.countByTenantId(tenantId) + 1;
        return "REC-" + year + "-" + String.format("%04d", count);
    }

    private FeePaymentView convertToDTO(FeePayment payment) {
        return convertToDTO(payment, (Map<Long, Long>) null);
    }

    private FeePaymentView convertToDTO(FeePayment payment, Map<Long, Long> deletableReceiptByStudent) {
        FeePaymentView dto = new FeePaymentView();
        dto.setId(payment.getId());
        dto.setStudentId(payment.getStudent().getId());
        dto.setStudentName(payment.getStudent().getFullName());
        dto.setAmountPaid(payment.getAmountPaid());
        dto.setPaymentDate(payment.getPaymentDate());
        dto.setPaymentMonth(payment.getPaymentMonth());
        dto.setPaymentYear(payment.getPaymentYear());
        dto.setPaymentMethod(payment.getPaymentMethod());
        dto.setReceiptNumber(payment.getReceiptNumber());
        dto.setNotes(payment.getNotes());
        dto.setCreatedDate(payment.getCreatedAt());

        if (deletableReceiptByStudent != null) {
            Long deletableId = deletableReceiptByStudent.get(payment.getStudent().getId());
            dto.setDeletable(payment.getId() != null && payment.getId().equals(deletableId));
        } else {
            Long tenantId = TenantContext.requireTenantId();
            Long deletableId = findDeletableReceiptId(tenantId, payment.getStudent().getId());
            dto.setDeletable(payment.getId() != null && payment.getId().equals(deletableId));
        }
        return dto;
    }
}
