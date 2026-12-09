package com.tuitiondesk.controller;

import com.tuitiondesk.view.FeePaymentView;
import com.tuitiondesk.view.PageResponseView;
import com.tuitiondesk.view.PaymentAllocationResponseView;
import com.tuitiondesk.service.FeePaymentService;
import com.tuitiondesk.service.FeeReceiptService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/fees")
public class FeePaymentController {

    @Autowired
    private FeePaymentService feePaymentService;

    @Autowired
    private FeeReceiptService feeReceiptService;

    @PostMapping
    public ResponseEntity<List<FeePaymentView>> recordPayment(@Valid @RequestBody FeePaymentView feePaymentDTO) {
        List<FeePaymentView> savedPayments = feePaymentService.recordPayment(feePaymentDTO);
        return new ResponseEntity<>(savedPayments, HttpStatus.CREATED);
    }

    @GetMapping("/allocation/{studentId}")
    public ResponseEntity<PaymentAllocationResponseView> getAllocationInfo(
            @PathVariable Long studentId,
            @RequestParam(required = false) BigDecimal amount) {
        return ResponseEntity.ok(feePaymentService.getAllocationInfo(studentId, amount));
    }

    @GetMapping(params = "page")
    public ResponseEntity<PageResponseView<FeePaymentView>> searchPayments(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String studentName,
            @RequestParam(required = false) String receiptNumber,
            @RequestParam(required = false) String paymentMonth,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paidFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate paidTo) {
        return ResponseEntity.ok(feePaymentService.searchPayments(
                page, size, studentName, receiptNumber, paymentMonth, paidFrom, paidTo));
    }

    @GetMapping
    public ResponseEntity<List<FeePaymentView>> getAllPayments() {
        List<FeePaymentView> payments = feePaymentService.getAllPayments();
        return ResponseEntity.ok(payments);
    }

    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<FeePaymentView>> getPaymentsByStudentId(@PathVariable Long studentId) {
        List<FeePaymentView> payments = feePaymentService.getPaymentsByStudentId(studentId);
        return ResponseEntity.ok(payments);
    }

    @GetMapping("/{id}")
    public ResponseEntity<FeePaymentView> getPaymentById(@PathVariable Long id) {
        FeePaymentView payment = feePaymentService.getPaymentById(id);
        return ResponseEntity.ok(payment);
    }

    @GetMapping("/{id}/receipt")
    public ResponseEntity<byte[]> downloadReceipt(@PathVariable Long id) {
        byte[] pdf = feeReceiptService.generateReceiptPdf(id);
        String filename = feeReceiptService.receiptFileName(id);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @PutMapping("/{id}")
    public ResponseEntity<FeePaymentView> updatePayment(@PathVariable Long id,
                                                        @Valid @RequestBody FeePaymentView feePaymentDTO) {
        FeePaymentView updatedPayment = feePaymentService.updatePayment(id, feePaymentDTO);
        return ResponseEntity.ok(updatedPayment);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePayment(@PathVariable Long id) {
        feePaymentService.deletePayment(id);
        return ResponseEntity.noContent().build();
    }
}
