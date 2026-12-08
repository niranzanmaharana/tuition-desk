package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class PaymentSheetCellView {

    private String month;
    private String monthLabel;
    /** PAID | PARTIAL | PENDING | NA */
    private String status;
    private BigDecimal amountPaid;
    /** True when this month is the student's joining month. */
    private boolean joinMonth;

}
