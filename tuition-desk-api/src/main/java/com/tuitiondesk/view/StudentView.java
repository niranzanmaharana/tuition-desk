package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class StudentView {
    private Long id;

    @NotBlank(message = "Full name is required")
    private String fullName;

    /** Auto-generated lifetime registration number (read-only). */
    private String registrationNumber;

    private LocalDate dateOfBirth;
    private String gender;
    private String parentName;
    private String contactNumber;
    private String email;
    private String address;
    private String classGrade;

    private Long courseId;
    private String courseName;
    private String courseCode;
    private BigDecimal monthlyFee;
    private String feeType;

    private Long batchId;
    private String batchName;
    private String batchCode;
    private Integer rollNumber;
    private Long enrollmentId;
    private boolean enrolled;
    private LocalDate enrolledDate;

    private LocalDate registrationDate;
    private String status;

    private boolean hasPhoto;
    /** Public URL path for the photo, e.g. {@code /uploads/students/student-12.jpg}. */
    private String photoUrl;

}
