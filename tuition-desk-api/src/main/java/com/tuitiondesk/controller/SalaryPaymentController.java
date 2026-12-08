package com.tuitiondesk.controller;

import com.tuitiondesk.service.SalaryPaymentService;
import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.view.SalaryAllocationResponseView;
import com.tuitiondesk.view.SalaryPaymentView;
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

    public SalaryPaymentController(SalaryPaymentService salaryPaymentService) {
        this.salaryPaymentService = salaryPaymentService;
    }

    @PostMapping
    public ResponseEntity<List<SalaryPaymentView>> recordPayment(@Valid @RequestBody SalaryPaymentView request) {
        return new ResponseEntity<>(salaryPaymentService.recordPayment(request), HttpStatus.CREATED);
    }

    @GetMapping("/allocation/{teacherId}")
    public ResponseEntity<SalaryAllocationResponseView> getAllocationInfo(
            @PathVariable Long teacherId,
            @RequestParam(required = false) BigDecimal amount) {
        return ResponseEntity.ok(salaryPaymentService.getAllocationInfo(teacherId, amount));
    }

    @GetMapping(params = "page")
    public ResponseEntity<PageResponseView<SalaryPaymentView>> searchPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String teacherName,
            @RequestParam(required = false) String referenceNumber,
            @RequestParam(required = false) String paymentMonth,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paidFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paidTo) {
        return ResponseEntity.ok(salaryPaymentService.searchPayments(
                page, size, teacherName, referenceNumber, paymentMonth, paidFrom, paidTo));
    }

    @GetMapping
    public ResponseEntity<List<SalaryPaymentView>> getAllPayments() {
        return ResponseEntity.ok(salaryPaymentService.getAllPayments());
    }

    @GetMapping("/teacher/{teacherId}")
    public ResponseEntity<List<SalaryPaymentView>> getPaymentsByTeacherId(@PathVariable Long teacherId) {
        return ResponseEntity.ok(salaryPaymentService.getPaymentsByTeacherId(teacherId));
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
