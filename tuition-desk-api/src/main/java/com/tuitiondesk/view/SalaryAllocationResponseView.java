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
public class SalaryAllocationResponseView {

    private Long teacherId;
    private String teacherName;
    private BigDecimal monthlySalary;
    private String lastPaidMonth;
    private String nextPaymentMonth;
    /** Amount still needed to complete nextPaymentMonth. */
    private BigDecimal openMonthRemaining;
    private List<String> previewMonths = new ArrayList<>();
}
