package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class EnrollmentView {

    private Long id;

    @NotNull(message = "Student is required")
    private Long studentId;

    private String studentName;

    @NotNull(message = "Course is required")
    private Long courseId;

    private String courseName;
    private String courseCode;

    @NotNull(message = "Batch is required")
    private Long batchId;

    private String batchName;
    private String batchCode;
    private Integer rollNumber;

    private BigDecimal monthlyFee;
    private String feeType;
    private LocalDate enrolledDate;
    private String status;
    private LocalDateTime createdAt;

}
