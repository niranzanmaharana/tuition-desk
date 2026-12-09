package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class BulkEnrollmentRequestView {

    @NotEmpty(message = "At least one student is required")
    private List<Long> studentIds = new ArrayList<>();

    @NotNull(message = "Course is required")
    private Long courseId;

    @NotNull(message = "Batch is required")
    private Long batchId;

    private LocalDate enrolledDate;

}
