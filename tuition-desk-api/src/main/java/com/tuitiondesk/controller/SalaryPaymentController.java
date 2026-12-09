package com.tuitiondesk.controller;

import com.tuitiondesk.service.SalaryPaymentService;
import com.tuitiondesk.service.UserAccountService;
import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.view.SalaryAllocationResponseView;
import com.tuitiondesk.view.SalaryPaymentView;
import com.tuitiondesk.view.UserAccountView;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/salaries")
public class SalaryPaymentController {

    private final SalaryPaymentService salaryPaymentService;
    private final UserAccountService userAccountService;

    public SalaryPaymentController(
            SalaryPaymentService salaryPaymentService, UserAccountService userAccountService) {
        this.salaryPaymentService = salaryPaymentService;
        this.userAccountService = userAccountService;
    }

    @GetMapping("/payable-staff")
    public ResponseEntity<List<UserAccountView>> listPayableStaff() {
        return ResponseEntity.ok(userAccountService.listPayableStaff());
    }

    @PostMapping
    public ResponseEntity<List<SalaryPaymentView>> recordPayment(@Valid @RequestBody SalaryPaymentView request) {
        return new ResponseEntity<>(salaryPaymentService.recordPayment(request), HttpStatus.CREATED);
    }

    @GetMapping("/allocation/{staffUserId}")
    public ResponseEntity<SalaryAllocationResponseView> getAllocationInfo(
            @PathVariable Long staffUserId,
            @RequestParam(required = false) BigDecimal amount) {
        return ResponseEntity.ok(salaryPaymentService.getAllocationInfo(staffUserId, amount));
    }

    @GetMapping(params = "page")
    public ResponseEntity<PageResponseView<SalaryPaymentView>> searchPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String staffName,
            @RequestParam(required = false) String teacherName,
            @RequestParam(required = false) String referenceNumber,
            @RequestParam(required = false) String paymentMonth,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paidFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paidTo) {
        String name = staffName != null ? staffName : teacherName;
        return ResponseEntity.ok(salaryPaymentService.searchPayments(
                page, size, name, referenceNumber, paymentMonth, paidFrom, paidTo));
    }

    @GetMapping
    public ResponseEntity<List<SalaryPaymentView>> getAllPayments() {
        return ResponseEntity.ok(salaryPaymentService.getAllPayments());
    }

    @GetMapping("/staff/{staffUserId}")
    public ResponseEntity<List<SalaryPaymentView>> getPaymentsByStaffUserId(@PathVariable Long staffUserId) {
        return ResponseEntity.ok(salaryPaymentService.getPaymentsByStaffUserId(staffUserId));
    }

    /** @deprecated Use {@code /staff/{staffUserId}}. */
    @GetMapping("/teacher/{teacherId}")
    public ResponseEntity<List<SalaryPaymentView>> getPaymentsByTeacherId(@PathVariable Long teacherId) {
        return ResponseEntity.ok(salaryPaymentService.getPaymentsByStaffUserId(teacherId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SalaryPaymentView> getPaymentById(@PathVariable Long id) {
        return ResponseEntity.ok(salaryPaymentService.getPaymentById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SalaryPaymentView> updatePayment(
            @PathVariable Long id,
            @Valid @RequestBody SalaryPaymentView request) {
        return ResponseEntity.ok(salaryPaymentService.updatePayment(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePayment(@PathVariable Long id) {
        salaryPaymentService.deletePayment(id);
        return ResponseEntity.noContent().build();
    }
}
