package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class UserAccountView {

    private Long id;

    @NotBlank
    @Size(max = 100)
    private String username;

    @Size(min = 6, max = 100)
    private String password;

    private String fullName;

    /** Auto-generated lifetime staff code (read-only). */
    private String staffCode;

    @NotNull
    private String role;

    private String status;
    private Long tenantId;
    private LocalDateTime createdDate;

    /** Staff designation template (required for STAFF). */
    private Long designationId;
    private String designationName;

    private String contactNumber;
    private String email;
    private String address;
    private LocalDate joinDate;
    private String qualification;

    @DecimalMin(value = "0.00", message = "Monthly salary must be 0 or greater")
    private BigDecimal monthlySalary;

    /** Materialized staff feature grants (from designation). */
    private java.util.List<StaffFeatureGrantView> permissions;

}
