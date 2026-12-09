package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * One paid month for the staff own-salary report (PAID or PARTIAL only).
 */
@Getter
@Setter
@NoArgsConstructor
public class MySalaryMonthView {

    /** YYYY-MM */
    private String month;
    private String monthLabel;
    /** PAID | PARTIAL */
    private String status;
    private BigDecimal amountPaid;
    private boolean joinMonth;
}
