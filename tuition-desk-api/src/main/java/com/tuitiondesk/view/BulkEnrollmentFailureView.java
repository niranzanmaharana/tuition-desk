package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class BulkEnrollmentFailureView {

    private Long studentId;
    private String studentName;
    private String message;

    public BulkEnrollmentFailureView(Long studentId, String studentName, String message) {
        this.studentId = studentId;
        this.studentName = studentName;
        this.message = message;
    }

}
