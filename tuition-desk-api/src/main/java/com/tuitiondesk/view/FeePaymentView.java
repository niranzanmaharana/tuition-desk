package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class FeePaymentView {
    private Long id;
    private Long studentId;
    private String studentName;
    private BigDecimal amountPaid;
    private LocalDate paymentDate;
    private String paymentMonth;
    private Integer paymentYear;
    private String paymentMethod;
    private String receiptNumber;
    private String notes;
    private LocalDateTime createdDate;
    /**
     * True when this is the student's latest payment month (only then may it be deleted).
     */
    private boolean deletable;
}
