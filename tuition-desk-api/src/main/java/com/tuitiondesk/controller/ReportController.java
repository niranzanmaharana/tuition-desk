package com.tuitiondesk.controller;

import com.tuitiondesk.view.DashboardSummaryResponseView;
import com.tuitiondesk.view.FeePaymentView;
import com.tuitiondesk.view.MonthlyCollectionReportResponseView;
import com.tuitiondesk.view.PaymentSheetView;
import com.tuitiondesk.view.PaymentStatusReportResponseView;
import com.tuitiondesk.view.MySalaryReportView;
import com.tuitiondesk.view.SalarySheetView;
import com.tuitiondesk.entity.FeePayment;
import com.tuitiondesk.service.FeePaymentService;
import com.tuitiondesk.service.ReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/reports")
public class ReportController {
    
    @Autowired
    private ReportService reportService;
    
    @Autowired
    private FeePaymentService feePaymentService;
    
    @GetMapping("/dashboard")
    public ResponseEntity<DashboardSummaryResponseView> getDashboardSummary(
            @RequestParam(required = false) String month) {
        return ResponseEntity.ok(reportService.getDashboardSummary(month));
    }

    @GetMapping("/payment-sheet")
    public ResponseEntity<PaymentSheetView> getPaymentSheet(
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long batchId,
            @RequestParam(required = false, defaultValue = "ALL") String enrollmentStatus) {
        return ResponseEntity.ok(reportService.getPaymentSheet(year, courseId, batchId, enrollmentStatus));
    }

    @GetMapping("/salary-sheet")
    public ResponseEntity<SalarySheetView> getSalarySheet(@RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(reportService.getSalarySheet(year));
    }

    @GetMapping("/my-salary-sheet")
    public ResponseEntity<MySalaryReportView> getMySalarySheet(@RequestParam(required = false) Integer year) {
        return ResponseEntity.ok(reportService.getMySalarySheet(year));
    }

    @GetMapping("/payment-status")
    public ResponseEntity<List<PaymentStatusReportResponseView>> getPaymentStatusReport(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) Integer year) {
        List<PaymentStatusReportResponseView> report = reportService.getPaymentStatusReport(month, year);
        return ResponseEntity.ok(report);
    }
    
    @GetMapping("/monthly-collection")
    public ResponseEntity<MonthlyCollectionReportResponseView> getMonthlyCollectionReport(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) Integer year) {
        MonthlyCollectionReportResponseView report = reportService.getMonthlyCollectionReport(month, year);
        return ResponseEntity.ok(report);
    }
    
    @GetMapping("/student-history/{studentId}")
    public ResponseEntity<List<FeePaymentView>> getStudentHistory(@PathVariable Long studentId) {
        List<FeePayment> payments = reportService.getStudentHistory(studentId);
        List<FeePaymentView> paymentDTOs = payments.stream()
                .map(p -> {
                    FeePaymentView dto = new FeePaymentView();
                    dto.setId(p.getId());
                    dto.setStudentId(p.getStudent().getId());
                    dto.setStudentName(p.getStudent().getFullName());
                    dto.setAmountPaid(p.getAmountPaid());
                    dto.setPaymentDate(p.getPaymentDate());
                    dto.setPaymentMonth(p.getPaymentMonth());
                    dto.setPaymentYear(p.getPaymentYear());
                    dto.setPaymentMethod(p.getPaymentMethod());
                    dto.setReceiptNumber(p.getReceiptNumber());
                    dto.setNotes(p.getNotes());
                    dto.setCreatedDate(p.getCreatedAt());
                    return dto;
                })
                .collect(Collectors.toList());
        return ResponseEntity.ok(paymentDTOs);
    }
    
    @GetMapping("/financial-summary")
    public ResponseEntity<MonthlyCollectionReportResponseView> getFinancialSummary(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        MonthlyCollectionReportResponseView report = reportService.getFinancialSummary(startDate, endDate);
        return ResponseEntity.ok(report);
    }
}
