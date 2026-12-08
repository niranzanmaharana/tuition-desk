package com.tuitiondesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "fee_payment")
public class FeePayment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @Column(name = "amount_paid", nullable = false)
    private BigDecimal amountPaid;

    @Column(name = "payment_date", nullable = false)
    private LocalDate paymentDate;

    @Column(name = "payment_month", length = 7)
    private String paymentMonth; // Format: YYYY-MM

    @Column(name = "payment_year")
    private Integer paymentYear;

    @Column(name = "payment_method")
    private String paymentMethod;

    @Column(name = "receipt_number", unique = true)
    private String receiptNumber;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    public FeePayment(Student student, BigDecimal amountPaid, LocalDate paymentDate,
                      String paymentMonth, Integer paymentYear, String paymentMethod, String notes) {
        this.student = student;
        this.amountPaid = amountPaid;
        this.paymentDate = paymentDate;
        this.paymentMonth = paymentMonth;
        this.paymentYear = paymentYear;
        this.paymentMethod = paymentMethod;
        this.notes = notes;
    }
}
