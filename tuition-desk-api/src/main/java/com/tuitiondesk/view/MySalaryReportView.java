package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Lean own-salary payload: profile + months with payment only.
 * The UI fills unpaid / before-join months for the calendar year.
 */
@Getter
@Setter
@NoArgsConstructor
public class MySalaryReportView {

    private Integer year;
    private Long staffUserId;
    private String staffUserName;
    private String contactNumber;
    private LocalDate joinDate;
    /** YYYY-MM — first month salary is due. */
    private String salaryStartMonth;
    private BigDecimal monthlySalary;
    /** Months in {@link #year} with PAID or PARTIAL amounts only. */
    private List<MySalaryMonthView> paidMonths = new ArrayList<>();
    private long outsideYearPaidCount;
    private BigDecimal outsideYearAmount = BigDecimal.ZERO;
    private List<String> outsideYearMonths = new ArrayList<>();
}
