package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class PaymentAllocationResponseView {

    private Long studentId;
    private String studentName;
    private Long courseId;
    private String courseName;
    private String feeType;
    private BigDecimal monthlyFee;
    private String lastPaidMonth;
    private String nextPaymentMonth;
    /** Amount still needed to complete nextPaymentMonth (0 if month is empty / full fee due). */
    private BigDecimal openMonthRemaining;
    private List<String> previewMonths = new ArrayList<>();

}
