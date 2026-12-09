package com.tuitiondesk.service;

import com.tuitiondesk.view.DashboardMonthSnapshotResponseView;
import com.tuitiondesk.view.DashboardSummaryResponseView;
import com.tuitiondesk.view.DashboardTrendResponseView;
import com.tuitiondesk.view.MonthlyCollectionReportResponseView;
import com.tuitiondesk.view.PaymentSheetCellView;
import com.tuitiondesk.view.PaymentSheetView;
import com.tuitiondesk.view.PaymentSheetRowView;
import com.tuitiondesk.view.PaymentStatusReportResponseView;
import com.tuitiondesk.view.MySalaryMonthView;
import com.tuitiondesk.view.MySalaryReportView;
import com.tuitiondesk.view.SalarySheetRowView;
import com.tuitiondesk.view.SalarySheetView;
import com.tuitiondesk.entity.Enrollment;
import com.tuitiondesk.entity.FeePayment;
import com.tuitiondesk.entity.SalaryPayment;
import com.tuitiondesk.entity.Student;
import com.tuitiondesk.entity.Role;
import com.tuitiondesk.entity.UserAccount;
import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.repository.BatchRepository;
import com.tuitiondesk.repository.CourseRepository;
import com.tuitiondesk.repository.EnrollmentRepository;
import com.tuitiondesk.repository.FeePaymentRepository;
import com.tuitiondesk.repository.SalaryPaymentRepository;
import com.tuitiondesk.repository.StudentRepository;
import com.tuitiondesk.repository.UserAccountRepository;
import com.tuitiondesk.security.TenantContext;
import com.tuitiondesk.util.AppDateFormats;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Month;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

@Service
@Transactional(readOnly = true)
public class ReportService {

    private final StudentRepository studentRepository;
    private final FeePaymentRepository feePaymentRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final CourseRepository courseRepository;
    private final BatchRepository batchRepository;
    private final UserAccountRepository userAccountRepository;
    private final SalaryPaymentRepository salaryPaymentRepository;
    private final EntitlementService entitlementService;

    private static final DateTimeFormatter MONTH_FORMATTER = AppDateFormats.API_MONTH_FORMATTER;

    public ReportService(
            StudentRepository studentRepository,
            FeePaymentRepository feePaymentRepository,
            EnrollmentRepository enrollmentRepository,
            CourseRepository courseRepository,
            BatchRepository batchRepository,
            UserAccountRepository userAccountRepository,
            SalaryPaymentRepository salaryPaymentRepository,
            EntitlementService entitlementService) {
        this.studentRepository = studentRepository;
        this.feePaymentRepository = feePaymentRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.courseRepository = courseRepository;
        this.batchRepository = batchRepository;
        this.userAccountRepository = userAccountRepository;
        this.salaryPaymentRepository = salaryPaymentRepository;
        this.entitlementService = entitlementService;
    }

    public PaymentSheetView getPaymentSheet(
            Integer year,
            Long courseId,
            Long batchId,
            String enrollmentStatus) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_FEE_SHEET, false);
        Long tenantId = TenantContext.requireTenantId();
        int reportYear = year != null ? year : YearMonth.now().getYear();
        String enrollmentFilter = enrollmentStatus != null ? enrollmentStatus.trim().toUpperCase(Locale.ROOT) : "ALL";
        String yearPrefix = reportYear + "-";

        List<Student> activeStudents = studentRepository.findByTenantIdAndStatus(tenantId, "ACTIVE");
        List<FeePayment> allPayments = feePaymentRepository.findByTenantIdOrderByPaymentDateDesc(tenantId);

        Map<String, BigDecimal> amountIndex = new HashMap<>();
        Map<Long, List<FeePayment>> paymentsByStudent = new HashMap<>();
        for (FeePayment payment : allPayments) {
            if (payment.getStudent() == null || payment.getPaymentMonth() == null || payment.getAmountPaid() == null) {
                continue;
            }
            Long studentId = payment.getStudent().getId();
            amountIndex.merge(studentId + "|" + payment.getPaymentMonth(), payment.getAmountPaid(), BigDecimal::add);
            paymentsByStudent.computeIfAbsent(studentId, id -> new ArrayList<>()).add(payment);
        }

        PaymentSheetView sheet = new PaymentSheetView();
        sheet.setYear(reportYear);

        List<String> monthLabels = new ArrayList<>();
        List<String> monthKeys = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            YearMonth ym = YearMonth.of(reportYear, m);
            monthKeys.add(ym.format(MONTH_FORMATTER));
            monthLabels.add(Month.of(m).getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
        }
        sheet.setMonthLabels(monthLabels);

        long paid = 0;
        long partial = 0;
        long pending = 0;
        List<PaymentSheetRowView> rows = new ArrayList<>();

        for (Student student : activeStudents) {
            Enrollment enrollment = enrollmentRepository
                    .findFirstByTenantIdAndStudentIdAndStatusOrderByEnrolledDateDesc(
                            tenantId, student.getId(), "ACTIVE")
                    .orElse(null);

            boolean enrolled = enrollment != null;
            if ("ENROLLED".equals(enrollmentFilter) && !enrolled) {
                continue;
            }
            if ("REGISTERED".equals(enrollmentFilter) && enrolled) {
                continue;
            }
            if (courseId != null && (!enrolled || enrollment.getCourse() == null
                    || !courseId.equals(enrollment.getCourse().getId()))) {
                continue;
            }
            if (batchId != null && (!enrolled || enrollment.getBatch() == null
                    || !batchId.equals(enrollment.getBatch().getId()))) {
                continue;
            }

            LocalDate joiningDate = enrolled ? enrollment.getEnrolledDate() : null;
            LocalDate batchStartDate = null;
            if (enrolled && enrollment.getBatch() != null) {
                batchStartDate = enrollment.getBatch().getStartDate();
            }

            YearMonth joiningMonth = joiningDate != null ? YearMonth.from(joiningDate) : null;
            YearMonth batchStartMonth = batchStartDate != null ? YearMonth.from(batchStartDate) : null;
            YearMonth feeStartMonth = enrolled ? latestMonth(joiningMonth, batchStartMonth) : null;
            BigDecimal monthlyFee = enrolled && enrollment.getCourse() != null
                    ? StudentService.resolveMonthlyFee(enrollment.getCourse())
                    : BigDecimal.ZERO;

            PaymentSheetRowView row = new PaymentSheetRowView();
            row.setStudentId(student.getId());
            row.setStudentName(student.getFullName());
            row.setClassGrade(student.getClassGrade());
            row.setEnrolled(enrolled);
            row.setJoiningDate(joiningDate);
            row.setBatchStartDate(batchStartDate);
            row.setFeeStartMonth(feeStartMonth != null ? feeStartMonth.format(MONTH_FORMATTER) : null);
            row.setMonthlyFee(monthlyFee);
            if (enrolled) {
                if (enrollment.getCourse() != null) {
                    row.setCourseId(enrollment.getCourse().getId());
                    row.setCourseName(enrollment.getCourse().getName());
                }
                if (enrollment.getBatch() != null) {
                    row.setBatchId(enrollment.getBatch().getId());
                    row.setBatchName(enrollment.getBatch().getName());
                }
                row.setRollNumber(enrollment.getRollNumber());
            }

            List<PaymentSheetCellView> cells = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                String monthKey = monthKeys.get(i);
                YearMonth cellMonth = YearMonth.parse(monthKey);

                PaymentSheetCellView cell = new PaymentSheetCellView();
                cell.setMonth(monthKey);
                cell.setMonthLabel(monthLabels.get(i));
                cell.setJoinMonth(joiningMonth != null && joiningMonth.equals(cellMonth));

                if (!enrolled) {
                    cell.setStatus("NA");
                    cell.setAmountPaid(BigDecimal.ZERO);
                } else {
                    boolean beforeFeeStart = feeStartMonth != null && cellMonth.isBefore(feeStartMonth);
                    if (beforeFeeStart) {
                        cell.setStatus("NA");
                        cell.setAmountPaid(BigDecimal.ZERO);
                    } else {
                        BigDecimal sum = amountIndex.getOrDefault(student.getId() + "|" + monthKey, BigDecimal.ZERO);
                        cell.setAmountPaid(sum);
                        if (sum.compareTo(BigDecimal.ZERO) <= 0) {
                            cell.setStatus("PENDING");
                            pending++;
                        } else if (monthlyFee.compareTo(BigDecimal.ZERO) > 0 && sum.compareTo(monthlyFee) < 0) {
                            cell.setStatus("PARTIAL");
                            partial++;
                        } else {
                            cell.setStatus("PAID");
                            paid++;
                        }
                    }
                }
                cells.add(cell);
            }
            row.setCells(cells);

            applyOutsideYearSpillover(
                    row,
                    paymentsByStudent.getOrDefault(student.getId(), List.of()),
                    yearPrefix,
                    feeStartMonth);

            rows.add(row);
        }

        sheet.setRows(rows);
        sheet.setPaidCellCount(paid);
        sheet.setPartialCellCount(partial);
        sheet.setPendingCellCount(pending);
        return sheet;
    }

    public SalarySheetView getSalarySheet(Integer year) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SALARY_SHEET, false);
        Long tenantId = TenantContext.requireTenantId();
        List<UserAccount> activeStaff = userAccountRepository
                .findByTenantIdAndRoleAndStatusOrderByFullNameAscUsernameAsc(tenantId, Role.STAFF, "ACTIVE");
        return buildSalarySheet(year, activeStaff, tenantId);
    }

    /**
     * Staff-only lean salary report: profile + paid/partial months for the year.
     * Unpaid / before-join months are left for the UI calendar to derive.
     */
    public MySalaryReportView getMySalarySheet(Integer year) {
        TenantContext.AuthPrincipal principal = TenantContext.get();
        if (principal == null || principal.role() != Role.STAFF) {
            throw new AccessDeniedException("Only staff can view their own salary report");
        }
        Long tenantId = TenantContext.requireTenantId();
        if (!entitlementService.isFeatureEnabled(tenantId, FeatureCodes.FEATURE_OWN_SALARY)) {
            throw new AccessDeniedException("Own salary report is not entitled for this organization");
        }
        UserAccount self = userAccountRepository.findById(principal.userId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        if (self.getTenant() == null || !tenantId.equals(self.getTenant().getId())) {
            throw new AccessDeniedException("Access denied");
        }

        int reportYear = year != null ? year : YearMonth.now().getYear();
        String yearPrefix = reportYear + "-";
        YearMonth salaryStartMonth = self.getJoinDate() != null
                ? YearMonth.from(self.getJoinDate())
                : YearMonth.now();
        BigDecimal monthlySalary = self.getMonthlySalary() != null
                ? self.getMonthlySalary()
                : BigDecimal.ZERO;

        List<SalaryPayment> payments =
                salaryPaymentRepository.findByTenantIdAndStaffUserId(tenantId, self.getId());

        Map<String, BigDecimal> amountByMonth = new HashMap<>();
        for (SalaryPayment payment : payments) {
            if (payment.getPaymentMonth() == null || payment.getAmountPaid() == null) {
                continue;
            }
            amountByMonth.merge(payment.getPaymentMonth(), payment.getAmountPaid(), BigDecimal::add);
        }

        MySalaryReportView report = new MySalaryReportView();
        report.setYear(reportYear);
        report.setStaffUserId(self.getId());
        report.setStaffUserName(
                self.getFullName() != null && !self.getFullName().isBlank()
                        ? self.getFullName()
                        : self.getUsername());
        report.setContactNumber(self.getContactNumber());
        report.setJoinDate(self.getJoinDate());
        report.setSalaryStartMonth(salaryStartMonth.format(MONTH_FORMATTER));
        report.setMonthlySalary(monthlySalary);

        List<MySalaryMonthView> paidMonths = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            YearMonth cellMonth = YearMonth.of(reportYear, m);
            if (cellMonth.isBefore(salaryStartMonth)) {
                continue;
            }
            String monthKey = cellMonth.format(MONTH_FORMATTER);
            BigDecimal sum = amountByMonth.getOrDefault(monthKey, BigDecimal.ZERO);
            if (sum.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            MySalaryMonthView month = new MySalaryMonthView();
            month.setMonth(monthKey);
            month.setMonthLabel(Month.of(m).getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
            month.setAmountPaid(sum);
            month.setJoinMonth(salaryStartMonth.equals(cellMonth));
            if (monthlySalary.compareTo(BigDecimal.ZERO) > 0 && sum.compareTo(monthlySalary) < 0) {
                month.setStatus("PARTIAL");
            } else {
                month.setStatus("PAID");
            }
            paidMonths.add(month);
        }
        report.setPaidMonths(paidMonths);

        TreeSet<String> outsideMonths = new TreeSet<>();
        BigDecimal outsideAmount = BigDecimal.ZERO;
        long outsideCount = 0;
        for (SalaryPayment payment : payments) {
            String month = payment.getPaymentMonth();
            if (month == null || month.startsWith(yearPrefix) || payment.getAmountPaid() == null) {
                continue;
            }
            YearMonth ym = YearMonth.parse(month);
            if (ym.isBefore(salaryStartMonth)) {
                continue;
            }
            outsideMonths.add(month);
            outsideAmount = outsideAmount.add(payment.getAmountPaid());
            outsideCount++;
        }
        report.setOutsideYearMonths(new ArrayList<>(outsideMonths));
        report.setOutsideYearAmount(outsideAmount);
        report.setOutsideYearPaidCount(outsideCount);
        return report;
    }

    private SalarySheetView buildSalarySheet(Integer year, List<UserAccount> staffList, Long tenantId) {
        int reportYear = year != null ? year : YearMonth.now().getYear();
        String yearPrefix = reportYear + "-";

        List<SalaryPayment> allPayments =
                salaryPaymentRepository.findByTenantIdOrderByPaymentDateDesc(tenantId);

        Map<String, BigDecimal> amountIndex = new HashMap<>();
        Map<Long, List<SalaryPayment>> paymentsByStaff = new HashMap<>();
        for (SalaryPayment payment : allPayments) {
            if (payment.getStaffUser() == null || payment.getPaymentMonth() == null || payment.getAmountPaid() == null) {
                continue;
            }
            Long staffUserId = payment.getStaffUser().getId();
            amountIndex.merge(staffUserId + "|" + payment.getPaymentMonth(), payment.getAmountPaid(), BigDecimal::add);
            paymentsByStaff.computeIfAbsent(staffUserId, id -> new ArrayList<>()).add(payment);
        }

        SalarySheetView sheet = new SalarySheetView();
        sheet.setYear(reportYear);

        List<String> monthLabels = new ArrayList<>();
        List<String> monthKeys = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            YearMonth ym = YearMonth.of(reportYear, m);
            monthKeys.add(ym.format(MONTH_FORMATTER));
            monthLabels.add(Month.of(m).getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
        }
        sheet.setMonthLabels(monthLabels);

        long paid = 0;
        long partial = 0;
        long pending = 0;
        List<SalarySheetRowView> rows = new ArrayList<>();

        for (UserAccount staff : staffList) {
            YearMonth salaryStartMonth = staff.getJoinDate() != null
                    ? YearMonth.from(staff.getJoinDate())
                    : YearMonth.now();
            BigDecimal monthlySalary = staff.getMonthlySalary() != null
                    ? staff.getMonthlySalary()
                    : BigDecimal.ZERO;

            SalarySheetRowView row = new SalarySheetRowView();
            row.setStaffUserId(staff.getId());
            row.setStaffUserName(
                    staff.getFullName() != null && !staff.getFullName().isBlank()
                            ? staff.getFullName()
                            : staff.getUsername());
            row.setContactNumber(staff.getContactNumber());
            row.setJoinDate(staff.getJoinDate());
            row.setSalaryStartMonth(salaryStartMonth.format(MONTH_FORMATTER));
            row.setMonthlySalary(monthlySalary);

            List<PaymentSheetCellView> cells = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                String monthKey = monthKeys.get(i);
                YearMonth cellMonth = YearMonth.parse(monthKey);

                PaymentSheetCellView cell = new PaymentSheetCellView();
                cell.setMonth(monthKey);
                cell.setMonthLabel(monthLabels.get(i));
                cell.setJoinMonth(salaryStartMonth.equals(cellMonth));

                if (cellMonth.isBefore(salaryStartMonth)) {
                    cell.setStatus("NA");
                    cell.setAmountPaid(BigDecimal.ZERO);
                } else {
                    BigDecimal sum = amountIndex.getOrDefault(staff.getId() + "|" + monthKey, BigDecimal.ZERO);
                    cell.setAmountPaid(sum);
                    if (sum.compareTo(BigDecimal.ZERO) <= 0) {
                        cell.setStatus("PENDING");
                        pending++;
                    } else if (monthlySalary.compareTo(BigDecimal.ZERO) > 0 && sum.compareTo(monthlySalary) < 0) {
                        cell.setStatus("PARTIAL");
                        partial++;
                    } else {
                        cell.setStatus("PAID");
                        paid++;
                    }
                }
                cells.add(cell);
            }
            row.setCells(cells);

            applySalaryOutsideYearSpillover(
                    row,
                    paymentsByStaff.getOrDefault(staff.getId(), List.of()),
                    yearPrefix,
                    salaryStartMonth);

            rows.add(row);
        }

        rows.sort(Comparator.comparing(
                SalarySheetRowView::getStaffUserName,
                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));

        sheet.setRows(rows);
        sheet.setPaidCellCount(paid);
        sheet.setPartialCellCount(partial);
        sheet.setPendingCellCount(pending);
        return sheet;
    }

    private void applySalaryOutsideYearSpillover(
            SalarySheetRowView row,
            List<SalaryPayment> teacherPayments,
            String yearPrefix,
            YearMonth salaryStartMonth) {
        TreeSet<String> months = new TreeSet<>();
        BigDecimal amount = BigDecimal.ZERO;
        long count = 0;

        for (SalaryPayment payment : teacherPayments) {
            String month = payment.getPaymentMonth();
            if (month == null || month.startsWith(yearPrefix) || payment.getAmountPaid() == null) {
                continue;
            }
            YearMonth ym = YearMonth.parse(month);
            if (ym.isBefore(salaryStartMonth)) {
                continue;
            }
            months.add(month);
            amount = amount.add(payment.getAmountPaid());
            count++;
        }

        row.setOutsideYearPaidCount(count);
        row.setOutsideYearAmount(amount);
        row.setOutsideYearMonths(new ArrayList<>(months));
    }

    private void applyOutsideYearSpillover(
            PaymentSheetRowView row,
            List<FeePayment> studentPayments,
            String yearPrefix,
            YearMonth feeStartMonth) {
        TreeSet<String> months = new TreeSet<>();
        BigDecimal amount = BigDecimal.ZERO;
        long count = 0;

        for (FeePayment payment : studentPayments) {
            String month = payment.getPaymentMonth();
            if (month == null || month.startsWith(yearPrefix) || payment.getAmountPaid() == null) {
                continue;
            }
            if (feeStartMonth != null) {
                YearMonth ym = YearMonth.parse(month);
                if (ym.isBefore(feeStartMonth)) {
                    continue;
                }
            }
            months.add(month);
            amount = amount.add(payment.getAmountPaid());
            count++;
        }

        row.setOutsideYearPaidCount(count);
        row.setOutsideYearAmount(amount);
        row.setOutsideYearMonths(new ArrayList<>(months));
    }

    public List<PaymentStatusReportResponseView> getPaymentStatusReport(String month, Integer year) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_FEE_COLLECTION_REPORT, false);
        Long tenantId = TenantContext.requireTenantId();
        List<PaymentStatusReportResponseView> report = new ArrayList<>();
        List<Student> activeStudents = studentRepository.findByTenantIdAndStatus(tenantId, "ACTIVE");

        String paymentMonth = month != null ? month : YearMonth.now().format(MONTH_FORMATTER);
        List<FeePayment> payments = feePaymentRepository.findByTenantIdAndPaymentMonth(tenantId, paymentMonth);

        Map<Long, BigDecimal> paidByStudent = new HashMap<>();
        for (FeePayment payment : payments) {
            if (payment.getStudent() == null || payment.getAmountPaid() == null) {
                continue;
            }
            paidByStudent.merge(payment.getStudent().getId(), payment.getAmountPaid(), BigDecimal::add);
        }

        for (Student student : activeStudents) {
            PaymentStatusReportResponseView dto = new PaymentStatusReportResponseView();
            dto.setStudentId(student.getId());
            dto.setStudentName(student.getFullName());
            dto.setClassGrade(student.getClassGrade());
            dto.setContactNumber(student.getContactNumber());
            dto.setPaymentMonth(paymentMonth);

            BigDecimal sum = paidByStudent.getOrDefault(student.getId(), BigDecimal.ZERO);
            if (sum.compareTo(BigDecimal.ZERO) > 0) {
                dto.setPaymentStatus("PAID");
                dto.setAmountPaid(sum);
            } else {
                dto.setPaymentStatus("PENDING");
                dto.setAmountPaid(BigDecimal.ZERO);
            }

            report.add(dto);
        }

        return report;
    }

    public DashboardSummaryResponseView getDashboardSummary(String month) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_DASHBOARD, false);
        Long tenantId = TenantContext.requireTenantId();
        YearMonth target = month != null && !month.isBlank()
                ? YearMonth.parse(month.trim())
                : YearMonth.now();
        YearMonth previous = target.minusMonths(1);

        List<Enrollment> activeEnrollments =
                enrollmentRepository.findByTenantIdAndStatusOrderByEnrolledDateDesc(tenantId, "ACTIVE");
        Map<Long, Enrollment> latestByStudent = new LinkedHashMap<>();
        for (Enrollment enrollment : activeEnrollments) {
            latestByStudent.putIfAbsent(enrollment.getStudent().getId(), enrollment);
        }

        MonthMetrics current = buildMonthMetrics(tenantId, target, latestByStudent);
        MonthMetrics prior = buildMonthMetrics(tenantId, previous, latestByStudent);

        DashboardSummaryResponseView dto = new DashboardSummaryResponseView();
        dto.setMonth(current.snapshot.getMonth());
        dto.setYear(target.getYear());
        dto.setMonthLabel(current.snapshot.getMonthLabel());

        long activeStudents = studentRepository.countByTenantIdAndStatus(tenantId, "ACTIVE");
        dto.setActiveStudents(activeStudents);
        dto.setActiveCourses(courseRepository.countByTenantIdAndStatus(tenantId, "ACTIVE"));
        dto.setActiveBatches(batchRepository.countByTenantIdAndStatus(tenantId, "ACTIVE"));

        long enrolledStudents = latestByStudent.size();
        dto.setEnrolledStudents(enrolledStudents);
        dto.setRegisteredOnlyStudents(Math.max(0, activeStudents - enrolledStudents));

        dto.setNewRegistrationsThisMonth(current.snapshot.getNewRegistrations());
        dto.setNewEnrollmentsThisMonth(current.snapshot.getNewEnrollments());
        dto.setCollectionThisMonth(current.snapshot.getCollection());
        dto.setExpectedFeesThisMonth(current.snapshot.getExpectedFees());
        dto.setPendingAmountThisMonth(current.snapshot.getPendingAmount());
        dto.setStudentsPaid(current.snapshot.getStudentsPaid());
        dto.setStudentsPartial(current.snapshot.getStudentsPartial());
        dto.setStudentsPending(current.snapshot.getStudentsPending());
        dto.setPaymentTransactions(current.snapshot.getPaymentTransactions());
        dto.setCashAmount(current.cashAmount);
        dto.setOnlineAmount(current.onlineAmount);
        dto.setBankTransferAmount(current.bankTransferAmount);

        dto.setPreviousMonth(prior.snapshot);
        dto.setCollectionTrend(trend(current.snapshot.getCollection(), prior.snapshot.getCollection(), true));
        dto.setPendingAmountTrend(trend(current.snapshot.getPendingAmount(), prior.snapshot.getPendingAmount(), false));
        dto.setExpectedFeesTrend(trend(current.snapshot.getExpectedFees(), prior.snapshot.getExpectedFees(), true));
        dto.setRegistrationsTrend(trend(current.snapshot.getNewRegistrations(), prior.snapshot.getNewRegistrations(), true));
        dto.setEnrollmentsTrend(trend(current.snapshot.getNewEnrollments(), prior.snapshot.getNewEnrollments(), true));
        dto.setStudentsPaidTrend(trend(current.snapshot.getStudentsPaid(), prior.snapshot.getStudentsPaid(), true));
        dto.setStudentsPartialTrend(trend(current.snapshot.getStudentsPartial(), prior.snapshot.getStudentsPartial(), false));
        dto.setStudentsPendingTrend(trend(current.snapshot.getStudentsPending(), prior.snapshot.getStudentsPending(), false));
        dto.setPaymentTransactionsTrend(
                trend(current.snapshot.getPaymentTransactions(), prior.snapshot.getPaymentTransactions(), true));
        return dto;
    }

    private MonthMetrics buildMonthMetrics(
            Long tenantId,
            YearMonth target,
            Map<Long, Enrollment> latestByStudent) {
        String monthKey = target.format(MONTH_FORMATTER);
        LocalDate monthStart = target.atDay(1);
        LocalDate monthEnd = target.atEndOfMonth();

        DashboardMonthSnapshotResponseView snapshot = new DashboardMonthSnapshotResponseView();
        snapshot.setMonth(monthKey);
        snapshot.setMonthLabel(
                target.getMonth().getDisplayName(TextStyle.FULL, Locale.ENGLISH) + " " + target.getYear());
        snapshot.setNewRegistrations(
                studentRepository.countByTenantIdAndStatusAndRegistrationDateBetween(
                        tenantId, "ACTIVE", monthStart, monthEnd));
        snapshot.setNewEnrollments(
                enrollmentRepository.countByTenantIdAndStatusAndEnrolledDateBetween(
                        tenantId, "ACTIVE", monthStart, monthEnd));

        List<FeePayment> monthPayments = feePaymentRepository.findByTenantIdAndPaymentMonth(tenantId, monthKey);
        Map<Long, BigDecimal> paidByStudent = new HashMap<>();
        BigDecimal collection = BigDecimal.ZERO;
        for (FeePayment payment : monthPayments) {
            if (payment.getAmountPaid() == null) {
                continue;
            }
            collection = collection.add(payment.getAmountPaid());
            if (payment.getStudent() != null) {
                paidByStudent.merge(payment.getStudent().getId(), payment.getAmountPaid(), BigDecimal::add);
            }
        }
        snapshot.setCollection(collection);
        snapshot.setPaymentTransactions(monthPayments.size());

        BigDecimal expected = BigDecimal.ZERO;
        BigDecimal pendingAmount = BigDecimal.ZERO;
        long paid = 0;
        long partial = 0;
        long pending = 0;

        for (Enrollment enrollment : latestByStudent.values()) {
            LocalDate joiningDate = enrollment.getEnrolledDate();
            LocalDate batchStartDate = enrollment.getBatch() != null ? enrollment.getBatch().getStartDate() : null;
            YearMonth joiningMonth = joiningDate != null ? YearMonth.from(joiningDate) : null;
            YearMonth batchStartMonth = batchStartDate != null ? YearMonth.from(batchStartDate) : null;
            YearMonth feeStartMonth = latestMonth(joiningMonth, batchStartMonth);
            if (feeStartMonth != null && target.isBefore(feeStartMonth)) {
                continue;
            }

            BigDecimal monthlyFee;
            try {
                monthlyFee = StudentService.resolveMonthlyFee(enrollment.getCourse());
            } catch (RuntimeException ex) {
                continue;
            }
            if (monthlyFee.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            expected = expected.add(monthlyFee);
            BigDecimal paidAmount = paidByStudent.getOrDefault(enrollment.getStudent().getId(), BigDecimal.ZERO);
            if (paidAmount.compareTo(BigDecimal.ZERO) <= 0) {
                pending++;
                pendingAmount = pendingAmount.add(monthlyFee);
            } else if (paidAmount.compareTo(monthlyFee) < 0) {
                partial++;
                pendingAmount = pendingAmount.add(monthlyFee.subtract(paidAmount));
            } else {
                paid++;
            }
        }

        snapshot.setExpectedFees(expected);
        snapshot.setPendingAmount(pendingAmount);
        snapshot.setStudentsPaid(paid);
        snapshot.setStudentsPartial(partial);
        snapshot.setStudentsPending(pending);

        MonthMetrics metrics = new MonthMetrics();
        metrics.snapshot = snapshot;
        metrics.cashAmount = sumByMethod(monthPayments, "CASH");
        metrics.onlineAmount = sumByMethod(monthPayments, "ONLINE");
        metrics.bankTransferAmount = sumByMethod(monthPayments, "BANK_TRANSFER");
        return metrics;
    }

    private DashboardTrendResponseView trend(BigDecimal current, BigDecimal previous, boolean positiveIsGood) {
        return new DashboardTrendResponseView(
                current != null ? current.doubleValue() : 0d,
                previous != null ? previous.doubleValue() : 0d,
                positiveIsGood);
    }

    private DashboardTrendResponseView trend(long current, long previous, boolean positiveIsGood) {
        return new DashboardTrendResponseView(current, previous, positiveIsGood);
    }

    private static final class MonthMetrics {
        private DashboardMonthSnapshotResponseView snapshot;
        private BigDecimal cashAmount = BigDecimal.ZERO;
        private BigDecimal onlineAmount = BigDecimal.ZERO;
        private BigDecimal bankTransferAmount = BigDecimal.ZERO;
    }

    public MonthlyCollectionReportResponseView getMonthlyCollectionReport(String month, Integer year) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_FEE_COLLECTION_REPORT, false);
        Long tenantId = TenantContext.requireTenantId();
        String paymentMonth = month != null ? month : YearMonth.now().format(MONTH_FORMATTER);
        Integer reportYear = year != null ? year : YearMonth.now().getYear();

        List<FeePayment> payments = feePaymentRepository.findByTenantIdAndPaymentMonth(tenantId, paymentMonth);

        MonthlyCollectionReportResponseView report = new MonthlyCollectionReportResponseView();
        report.setPaymentMonth(paymentMonth);
        report.setPaymentYear(reportYear);

        BigDecimal totalCollection = payments.stream()
                .map(FeePayment::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        report.setTotalCollection(totalCollection);
        report.setPaidCount((long) payments.size());

        long totalActiveStudents = studentRepository.findByTenantIdAndStatus(tenantId, "ACTIVE").size();
        report.setPendingCount(totalActiveStudents - payments.size());

        report.setCashAmount(sumByMethod(payments, "CASH"));
        report.setOnlineAmount(sumByMethod(payments, "ONLINE"));
        report.setBankTransferAmount(sumByMethod(payments, "BANK_TRANSFER"));

        return report;
    }

    public List<FeePayment> getStudentHistory(Long studentId) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_FEE_COLLECTION_REPORT, false);
        Long tenantId = TenantContext.requireTenantId();
        studentRepository.findByIdAndTenantId(studentId, tenantId)
                .orElseThrow(() -> new RuntimeException("Student not found"));
        return feePaymentRepository.findByTenantIdAndStudentId(tenantId, studentId);
    }

    public MonthlyCollectionReportResponseView getFinancialSummary(
            LocalDate startDate,
            LocalDate endDate) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_FEE_COLLECTION_REPORT, false);
        Long tenantId = TenantContext.requireTenantId();
        List<FeePayment> payments = feePaymentRepository.findByTenantIdOrderByPaymentDateDesc(tenantId).stream()
                .filter(p -> !p.getPaymentDate().isBefore(startDate) && !p.getPaymentDate().isAfter(endDate))
                .toList();

        MonthlyCollectionReportResponseView report = new MonthlyCollectionReportResponseView();
        report.setTotalCollection(payments.stream()
                .map(FeePayment::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        report.setPaidCount((long) payments.size());
        report.setCashAmount(sumByMethod(payments, "CASH"));
        report.setOnlineAmount(sumByMethod(payments, "ONLINE"));
        report.setBankTransferAmount(sumByMethod(payments, "BANK_TRANSFER"));
        return report;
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

    private BigDecimal sumByMethod(List<FeePayment> payments, String method) {
        return payments.stream()
                .filter(p -> method.equalsIgnoreCase(p.getPaymentMethod()))
                .map(FeePayment::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
