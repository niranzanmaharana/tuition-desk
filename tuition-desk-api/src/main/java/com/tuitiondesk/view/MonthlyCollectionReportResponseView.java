package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
public class MonthlyCollectionReportResponseView {
    private String paymentMonth;
    private Integer paymentYear;
    private BigDecimal totalCollection;
    private Long paidCount;
    private Long pendingCount;
    private BigDecimal cashAmount;
    private BigDecimal onlineAmount;
    private BigDecimal bankTransferAmount;
}
