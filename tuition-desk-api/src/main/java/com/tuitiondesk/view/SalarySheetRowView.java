package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class SalarySheetRowView {

    private Long staffUserId;
    private String staffUserName;
    private String contactNumber;
    private LocalDate joinDate;
    /** YYYY-MM — first month salary is due. */
    private String salaryStartMonth;
    private BigDecimal monthlySalary;
    private List<PaymentSheetCellView> cells = new ArrayList<>();
    /** Payments whose paymentMonth is outside the report calendar year (after salary start). */
    private long outsideYearPaidCount;
    private BigDecimal outsideYearAmount = BigDecimal.ZERO;
    private List<String> outsideYearMonths = new ArrayList<>();
}
