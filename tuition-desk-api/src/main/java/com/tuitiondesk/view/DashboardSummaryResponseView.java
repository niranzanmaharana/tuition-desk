package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class DashboardSummaryResponseView {
    private String month;
    private String monthLabel;
    private Integer year;

    private long activeStudents;
    private long enrolledStudents;
    private long registeredOnlyStudents;
    private long newRegistrationsThisMonth;
    private long newEnrollmentsThisMonth;

    private long activeCourses;
    private long activeBatches;

    private BigDecimal collectionThisMonth = BigDecimal.ZERO;
    private BigDecimal expectedFeesThisMonth = BigDecimal.ZERO;
    private BigDecimal pendingAmountThisMonth = BigDecimal.ZERO;
    private BigDecimal cashAmount = BigDecimal.ZERO;
    private BigDecimal onlineAmount = BigDecimal.ZERO;
    private BigDecimal bankTransferAmount = BigDecimal.ZERO;

    private long studentsPaid;
    private long studentsPartial;
    private long studentsPending;
    private long paymentTransactions;

    private DashboardMonthSnapshotResponseView previousMonth;
    private DashboardTrendResponseView collectionTrend;
    private DashboardTrendResponseView pendingAmountTrend;
    private DashboardTrendResponseView expectedFeesTrend;
    private DashboardTrendResponseView registrationsTrend;
    private DashboardTrendResponseView enrollmentsTrend;
    private DashboardTrendResponseView studentsPaidTrend;
    private DashboardTrendResponseView studentsPartialTrend;
    private DashboardTrendResponseView studentsPendingTrend;
    private DashboardTrendResponseView paymentTransactionsTrend;

}
