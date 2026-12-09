package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;

/** Month-scoped metrics used for MoM trend comparison. */
@Getter
@Setter
@NoArgsConstructor
public class DashboardMonthSnapshotResponseView {
    private String month;
    private String monthLabel;

    private long newRegistrations;
    private long newEnrollments;
    private long studentsPaid;
    private long studentsPartial;
    private long studentsPending;
    private long paymentTransactions;

    private BigDecimal collection = BigDecimal.ZERO;
    private BigDecimal expectedFees = BigDecimal.ZERO;
    private BigDecimal pendingAmount = BigDecimal.ZERO;

}
