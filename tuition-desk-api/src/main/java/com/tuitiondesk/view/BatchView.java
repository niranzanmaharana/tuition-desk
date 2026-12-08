package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class BatchView {

    private Long id;

    @NotNull(message = "Course is required")
    private Long courseId;

    private String courseName;
    private String courseCode;

    @NotBlank(message = "Batch name is required")
    private String name;

    /** Auto-generated on create; returned for display. */
    private String code;

    private String schedule;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer capacity;
    private String status;
    private LocalDateTime createdAt;

}
