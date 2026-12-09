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
public class PaymentSheetRowView {

    private Long studentId;
    private String studentName;
    private String classGrade;
    private boolean enrolled;
    private Long courseId;
    private String courseName;
    private Long batchId;
    private String batchName;
    private Integer rollNumber;
    private LocalDate joiningDate;
    private LocalDate batchStartDate;
    /** YYYY-MM — latest of joining month and batch start month. */
    private String feeStartMonth;
    private BigDecimal monthlyFee;
    private List<PaymentSheetCellView> cells = new ArrayList<>();
    /** Payments whose paymentMonth is outside the report calendar year (after fee start). */
    private long outsideYearPaidCount;
    private BigDecimal outsideYearAmount = BigDecimal.ZERO;
    private List<String> outsideYearMonths = new ArrayList<>();

}
