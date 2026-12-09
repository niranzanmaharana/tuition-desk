package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class StudentBulkRowResultView {

    private int rowNumber;
    private String fullName;
    private LocalDate dateOfBirth;
    private String gender;
    private String parentName;
    private String contactNumber;
    private String email;
    private String address;
    private String classGrade;
    private LocalDate registrationDate;
    private String status;
    private String exception;
    private Long studentId;

}
