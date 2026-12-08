package com.tuitiondesk.view;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class SalaryPaymentView {

    private Long id;

    @NotNull(message = "Teacher is required")
    private Long teacherId;

    private String teacherName;

    @NotNull(message = "Amount paid is required")
    @DecimalMin(value = "0.01", message = "Amount paid must be greater than zero")
    private BigDecimal amountPaid;

    private LocalDate paymentDate;

    /** Assigned automatically from the teacher's open salary month. */
    private String paymentMonth;

    private String paymentMethod;
    private String referenceNumber;
    private String notes;
    private LocalDateTime createdDate;

    /**
     * True when this is the teacher's latest payment month receipt (only then may it be deleted).
     */
    private boolean deletable;
}
