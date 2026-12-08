package com.tuitiondesk.view;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class TeacherView {

    private Long id;

    @NotBlank(message = "Full name is required")
    private String fullName;

    private String contactNumber;

    private String email;

    private String address;

    private LocalDate joinDate;

    @NotNull(message = "Monthly salary is required")
    @DecimalMin(value = "0.00", message = "Monthly salary must be 0 or greater")
    private BigDecimal monthlySalary;

    private String status;
}
