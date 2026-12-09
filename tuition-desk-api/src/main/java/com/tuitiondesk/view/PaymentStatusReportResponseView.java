package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class PaymentStatusReportResponseView {
    private Long studentId;
    private String studentName;
    private String classGrade;
    private String contactNumber;
    private String paymentStatus;
    private BigDecimal amountPaid;
    private String paymentMonth;
}
