package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class CourseView {

    private Long id;

    @NotBlank(message = "Course name is required")
    private String name;

    /** Auto-generated on create; returned for display. */
    private String code;
    private String description;
    private String classGrade;

    /** Selected subject IDs for create/update */
    private List<Long> subjectIds = new ArrayList<>();

    /** Resolved subjects for responses */
    private List<SubjectView> subjects = new ArrayList<>();

    @NotBlank(message = "Fee type is required")
    @Pattern(regexp = "MONTHLY|YEARLY", message = "Fee type must be MONTHLY or YEARLY")
    private String feeType;

    @NotNull(message = "Fee amount is required")
    @DecimalMin(value = "0.01", message = "Fee amount must be greater than 0")
    private BigDecimal feeAmount;

    private Integer durationMonths;
    private String status;
    private LocalDateTime createdAt;
    private Long batchCount;

}
