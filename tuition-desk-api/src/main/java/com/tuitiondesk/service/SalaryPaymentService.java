package com.tuitiondesk.service;

import com.tuitiondesk.entity.Role;
import com.tuitiondesk.entity.SalaryPayment;
import com.tuitiondesk.entity.Tenant;
import com.tuitiondesk.entity.UserAccount;
import com.tuitiondesk.entitlement.FeatureCodes;
import com.tuitiondesk.repository.SalaryPaymentRepository;
import com.tuitiondesk.repository.TenantRepository;
import com.tuitiondesk.repository.UserAccountRepository;
import com.tuitiondesk.repository.spec.SalaryPaymentSpecs;
import com.tuitiondesk.security.TenantContext;
import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.view.SalaryAllocationResponseView;
import com.tuitiondesk.view.SalaryPaymentView;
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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

@Service
@Transactional
public class SalaryPaymentService {

    private final SalaryPaymentRepository salaryPaymentRepository;
    private final UserAccountRepository userAccountRepository;
    private final TenantRepository tenantRepository;
    private final EntitlementService entitlementService;

    public SalaryPaymentService(
            SalaryPaymentRepository salaryPaymentRepository,
            UserAccountRepository userAccountRepository,
            TenantRepository tenantRepository,
            EntitlementService entitlementService) {
        this.salaryPaymentRepository = salaryPaymentRepository;
        this.userAccountRepository = userAccountRepository;
        this.tenantRepository = tenantRepository;
        this.entitlementService = entitlementService;
    }

    public SalaryAllocationResponseView getAllocationInfo(Long staffUserId, BigDecimal amount) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SALARY_RECORD, true);
        Long tenantId = TenantContext.requireTenantId();
        UserAccount staff = requirePayableStaff(staffUserId, tenantId);

        BigDecimal monthlySalary = normalizeSalary(staff.getMonthlySalary());
        Map<String, BigDecimal> paidByMonth = sumPaidByMonth(tenantId, staffUserId);
        YearMonth salaryStart = resolveSalaryStartMonth(staff);
        YearMonth openMonth = resolveOpenMonth(salaryStart, monthlySalary, paidByMonth);
        BigDecimal alreadyPaid = paidByMonth.getOrDefault(formatMonth(openMonth), BigDecimal.ZERO);
        BigDecimal openRemaining = monthlySalary.subtract(alreadyPaid).max(BigDecimal.ZERO);

        SalaryAllocationResponseView info = new SalaryAllocationResponseView();
        info.setStaffUserId(staff.getId());
        info.setStaffUserName(displayName(staff));
        info.setMonthlySalary(monthlySalary);
        info.setLastPaidMonth(findLastFullyPaidMonth(salaryStart, monthlySalary, paidByMonth));
        info.setNextPaymentMonth(formatMonth(openMonth));
        info.setOpenMonthRemaining(openRemaining);

        if (amount != null && amount.compareTo(BigDecimal.ZERO) > 0 && amount.compareTo(openRemaining) <= 0) {
            info.setPreviewMonths(List.of(formatMonth(openMonth)));
        }
        return info;
    }

    public List<SalaryPaymentView> recordPayment(SalaryPaymentView request) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SALARY_RECORD, true);
        Long tenantId = TenantContext.requireTenantId();
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new RuntimeException("Tenant not found"));

        if (request.getStaffUserId() == null) {
            throw new RuntimeException("Staff is required");
        }
        if (request.getAmountPaid() == null || request.getAmountPaid().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Amount paid must be greater than zero");
        }

        UserAccount staff = requirePayableStaff(request.getStaffUserId(), tenantId);
        BigDecimal monthlySalary = normalizeSalary(staff.getMonthlySalary());
        if (monthlySalary.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Staff monthly salary must be greater than zero");
        }

        Map<String, BigDecimal> paidByMonth = sumPaidByMonth(tenantId, staff.getId());
        YearMonth salaryStart = resolveSalaryStartMonth(staff);
        YearMonth openMonth = resolveOpenMonth(salaryStart, monthlySalary, paidByMonth);
        String monthKey = formatMonth(openMonth);
        BigDecimal alreadyPaid = paidByMonth.getOrDefault(monthKey, BigDecimal.ZERO);
        BigDecimal remainingDue = monthlySalary.subtract(alreadyPaid).max(BigDecimal.ZERO);
        if (remainingDue.compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("No open salary month available to record against");
        }

        BigDecimal amount = request.getAmountPaid().setScale(2, RoundingMode.HALF_UP);
        rejectIfExceedsRemaining(amount, remainingDue, monthKey, "salary");

        LocalDate paymentDate = request.getPaymentDate() != null ? request.getPaymentDate() : LocalDate.now();
        String method = request.getPaymentMethod() != null && !request.getPaymentMethod().isBlank()
                ? request.getPaymentMethod().trim().toUpperCase()
                : "CASH";

        SalaryPayment payment = new SalaryPayment();
        payment.setTenant(tenant);
        payment.setStaffUser(staff);
        payment.setAmountPaid(amount);
        payment.setPaymentDate(paymentDate);
        payment.setPaymentMonth(monthKey);
        payment.setPaymentMethod(method);
        payment.setReferenceNumber(blankToNull(request.getReferenceNumber()));
        payment.setNotes(blankToNull(request.getNotes()));

        return List.of(convertToDTO(salaryPaymentRepository.save(payment)));
    }

    public SalaryPaymentView updatePayment(Long id, SalaryPaymentView request) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SALARY_EDIT, true);
        SalaryPayment existing = requirePayment(id);
        Long tenantId = TenantContext.requireTenantId();
        Long staffUserId = existing.getStaffUser().getId();
        Long editableId = findDeletableReceiptId(tenantId, staffUserId);
        if (editableId == null || !editableId.equals(existing.getId())) {
            throw new RuntimeException(
                    "Only the newest receipt for the latest payment month can be edited so the payment sequence stays continuous.");
        }
        if (request.getAmountPaid() == null || request.getAmountPaid().compareTo(BigDecimal.ZERO) <= 0) {
            throw new RuntimeException("Amount paid must be greater than zero");
        }

        UserAccount staff = existing.getStaffUser();
        BigDecimal monthlySalary = normalizeSalary(staff.getMonthlySalary());
        String monthKey = existing.getPaymentMonth();
        BigDecimal otherPaid = salaryPaymentRepository
                .findAllByTenantIdAndStaffUserIdAndPaymentMonth(tenantId, staffUserId, monthKey)
                .stream()
                .filter(payment -> !payment.getId().equals(existing.getId()))
                .map(SalaryPayment::getAmountPaid)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal maxAllowed = monthlySalary.subtract(otherPaid).max(BigDecimal.ZERO);
        BigDecimal amount = request.getAmountPaid().setScale(2, RoundingMode.HALF_UP);
        rejectIfExceedsRemaining(amount, maxAllowed, monthKey, "salary");

        existing.setAmountPaid(amount);
        if (request.getPaymentDate() != null) {
            existing.setPaymentDate(request.getPaymentDate());
        }
        if (request.getPaymentMethod() != null && !request.getPaymentMethod().isBlank()) {
            existing.setPaymentMethod(request.getPaymentMethod().trim().toUpperCase());
        }
        existing.setReferenceNumber(blankToNull(request.getReferenceNumber()));
        existing.setNotes(blankToNull(request.getNotes()));

        return convertToDTO(salaryPaymentRepository.save(existing));
    }

    public PageResponseView<SalaryPaymentView> searchPayments(
            int page,
            int size,
            String staffName,
            String referenceNumber,
            String paymentMonth,
            LocalDate paidFrom,
            LocalDate paidTo) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SALARY_RECORD, false);
        Long tenantId = TenantContext.requireTenantId();
        int pageIndex = Math.max(page, 0);
        int pageSize = size > 0 ? Math.min(size, 100) : 20;

        Specification<SalaryPayment> spec = Specification
                .where(SalaryPaymentSpecs.tenantId(tenantId))
                .and(SalaryPaymentSpecs.staffNameContains(staffName))
                .and(SalaryPaymentSpecs.referenceContains(referenceNumber))
                .and(SalaryPaymentSpecs.paymentMonthEquals(paymentMonth))
                .and(SalaryPaymentSpecs.paymentDateBetween(paidFrom, paidTo));

        Page<SalaryPayment> result = salaryPaymentRepository.findAll(
                spec,
                PageRequest.of(pageIndex, pageSize, Sort.by(Sort.Direction.DESC, "paymentDate", "id")));

        Map<Long, Long> deletableByStaff = new HashMap<>();
        for (SalaryPayment payment : result.getContent()) {
            Long staffUserId = payment.getStaffUser().getId();
            deletableByStaff.computeIfAbsent(
                    staffUserId,
                    id -> findDeletableReceiptId(tenantId, id));
        }

        List<SalaryPaymentView> content = result.getContent().stream()
                .map(payment -> convertToDTO(payment, deletableByStaff))
                .collect(Collectors.toList());
        return PageResponseView.map(result, content);
    }

    public List<SalaryPaymentView> getAllPayments() {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SALARY_RECORD, false);
        Long tenantId = TenantContext.requireTenantId();
        List<SalaryPayment> payments = salaryPaymentRepository.findByTenantIdOrderByPaymentDateDesc(tenantId);
        return payments.stream()
                .map(payment -> convertToDTO(payment, deletableReceiptByStaff(payments)))
                .collect(Collectors.toList());
    }

    public List<SalaryPaymentView> getPaymentsByStaffUserId(Long staffUserId) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SALARY_RECORD, false);
        Long tenantId = TenantContext.requireTenantId();
        requireStaffInTenant(staffUserId, tenantId);
        List<SalaryPayment> payments =
                salaryPaymentRepository.findByTenantIdAndStaffUserIdOrderByPaymentMonthDesc(tenantId, staffUserId);
        return payments.stream()
                .map(payment -> convertToDTO(payment, deletableReceiptByStaff(payments)))
                .collect(Collectors.toList());
    }

    public SalaryPaymentView getPaymentById(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SALARY_RECORD, false);
        return convertToDTO(requirePayment(id));
    }

    public void deletePayment(Long id) {
        entitlementService.requireFeature(FeatureCodes.FEATURE_SALARY_EDIT, true);
        SalaryPayment payment = requirePayment(id);
        Long tenantId = TenantContext.requireTenantId();
        Long staffUserId = payment.getStaffUser().getId();
        Long deletableId = findDeletableReceiptId(tenantId, staffUserId);

        if (deletableId == null || !deletableId.equals(payment.getId())) {
            throw new RuntimeException(
                    "Only the newest receipt for the latest payment month can be deleted so the payment sequence stays continuous.");
        }

        salaryPaymentRepository.delete(payment);
    }

    private UserAccount requirePayableStaff(Long staffUserId, Long tenantId) {
        UserAccount staff = requireStaffInTenant(staffUserId, tenantId);
        if (!"ACTIVE".equalsIgnoreCase(staff.getStatus())) {
            throw new RuntimeException("Cannot record salary for an inactive staff member");
        }
        return staff;
    }

    private UserAccount requireStaffInTenant(Long staffUserId, Long tenantId) {
        UserAccount user = userAccountRepository.findById(staffUserId)
                .orElseThrow(() -> new RuntimeException("Staff user not found"));
        if (user.getTenant() == null || !tenantId.equals(user.getTenant().getId()) || user.getRole() != Role.STAFF) {
            throw new RuntimeException("Staff user not found");
        }
        return user;
    }

    private YearMonth resolveSalaryStartMonth(UserAccount staff) {
        if (staff.getJoinDate() != null) {
            return YearMonth.from(staff.getJoinDate());
        }
        return YearMonth.now();
    }

    private Map<String, BigDecimal> sumPaidByMonth(Long tenantId, Long staffUserId) {
        List<SalaryPayment> payments = salaryPaymentRepository.findByTenantIdAndStaffUserId(tenantId, staffUserId);
        Map<String, BigDecimal> sums = new HashMap<>();
        for (SalaryPayment payment : payments) {
            if (payment.getPaymentMonth() == null || payment.getAmountPaid() == null) {
                continue;
            }
            sums.merge(payment.getPaymentMonth(), payment.getAmountPaid(), BigDecimal::add);
        }
        return sums;
    }

    private YearMonth resolveOpenMonth(
            YearMonth salaryStart,
            BigDecimal monthlySalary,
            Map<String, BigDecimal> paidByMonth) {
        if (paidByMonth.isEmpty()) {
            return salaryStart;
        }

        YearMonth lastPaidMonth = paidByMonth.keySet().stream()
                .map(YearMonth::parse)
                .max(Comparator.naturalOrder())
                .orElse(salaryStart);

        YearMonth cursor = salaryStart;
        while (!cursor.isAfter(lastPaidMonth)) {
            BigDecimal paid = paidByMonth.getOrDefault(formatMonth(cursor), BigDecimal.ZERO);
            if (paid.compareTo(monthlySalary) < 0) {
                return cursor;
            }
            cursor = cursor.plusMonths(1);
        }
        return cursor;
    }

    private String findLastFullyPaidMonth(
            YearMonth salaryStart,
            BigDecimal monthlySalary,
            Map<String, BigDecimal> paidByMonth) {
        String last = null;
        if (paidByMonth.isEmpty()) {
            return null;
        }
        YearMonth lastPaidMonth = paidByMonth.keySet().stream()
                .map(YearMonth::parse)
                .max(Comparator.naturalOrder())
                .orElse(salaryStart);
        YearMonth cursor = salaryStart;
        while (!cursor.isAfter(lastPaidMonth)) {
            BigDecimal paid = paidByMonth.getOrDefault(formatMonth(cursor), BigDecimal.ZERO);
            if (paid.compareTo(monthlySalary) >= 0) {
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

    private SalaryPayment requirePayment(Long id) {
        Long tenantId = TenantContext.requireTenantId();
        SalaryPayment payment = salaryPaymentRepository.findByIdAndTenantId(id, tenantId)
                .orElseThrow(() -> new RuntimeException("Salary payment not found"));
        if (payment.getStaffUser() == null) {
            throw new RuntimeException("Salary payment is missing staff linkage; re-run migration");
        }
        return payment;
    }

    private Long findDeletableReceiptId(Long tenantId, Long staffUserId) {
        String latestMonth = salaryPaymentRepository.findLatestPaymentMonth(tenantId, staffUserId).orElse(null);
        if (latestMonth == null) {
            return null;
        }
        List<SalaryPayment> inMonth = salaryPaymentRepository
                .findAllByTenantIdAndStaffUserIdAndPaymentMonth(tenantId, staffUserId, latestMonth);
        return inMonth.stream()
                .map(SalaryPayment::getId)
                .max(Comparator.naturalOrder())
                .orElse(null);
    }

    private Map<Long, Long> deletableReceiptByStaff(List<SalaryPayment> payments) {
        Map<Long, TreeMap<String, Long>> latestReceiptByStaffMonth = new HashMap<>();
        for (SalaryPayment payment : payments) {
            if (payment.getPaymentMonth() == null || payment.getStaffUser() == null || payment.getId() == null) {
                continue;
            }
            Long staffUserId = payment.getStaffUser().getId();
            latestReceiptByStaffMonth
                    .computeIfAbsent(staffUserId, id -> new TreeMap<>())
                    .merge(payment.getPaymentMonth(), payment.getId(), Math::max);
        }
        Map<Long, Long> deletable = new HashMap<>();
        for (Map.Entry<Long, TreeMap<String, Long>> entry : latestReceiptByStaffMonth.entrySet()) {
            Map.Entry<String, Long> lastMonth = entry.getValue().lastEntry();
            if (lastMonth != null) {
                deletable.put(entry.getKey(), lastMonth.getValue());
            }
        }
        return deletable;
    }

    private SalaryPaymentView convertToDTO(SalaryPayment payment) {
        return convertToDTO(payment, (Map<Long, Long>) null);
    }

    private SalaryPaymentView convertToDTO(SalaryPayment payment, Map<Long, Long> deletableReceiptByStaff) {
        SalaryPaymentView dto = new SalaryPaymentView();
        dto.setId(payment.getId());
        dto.setStaffUserId(payment.getStaffUser().getId());
        dto.setStaffUserName(displayName(payment.getStaffUser()));
        dto.setAmountPaid(payment.getAmountPaid());
        dto.setPaymentDate(payment.getPaymentDate());
        dto.setPaymentMonth(payment.getPaymentMonth());
        dto.setPaymentMethod(payment.getPaymentMethod());
        dto.setReferenceNumber(payment.getReferenceNumber());
        dto.setNotes(payment.getNotes());
        dto.setCreatedDate(payment.getCreatedAt());

        if (deletableReceiptByStaff != null) {
            Long deletableId = deletableReceiptByStaff.get(payment.getStaffUser().getId());
            dto.setDeletable(payment.getId() != null && payment.getId().equals(deletableId));
        } else {
            Long tenantId = TenantContext.requireTenantId();
            Long deletableId = findDeletableReceiptId(tenantId, payment.getStaffUser().getId());
            dto.setDeletable(payment.getId() != null && payment.getId().equals(deletableId));
        }
        return dto;
    }

    private static String displayName(UserAccount staff) {
        if (staff.getFullName() != null && !staff.getFullName().isBlank()) {
            return staff.getFullName();
        }
        return staff.getUsername();
    }

    private static BigDecimal normalizeSalary(BigDecimal salary) {
        if (salary == null || salary.compareTo(BigDecimal.ZERO) < 0) {
            throw new RuntimeException("Staff monthly salary is not configured");
        }
        return salary.setScale(2, RoundingMode.HALF_UP);
    }

    private static String formatMonth(YearMonth month) {
        return month.toString();
    }

    private static String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
