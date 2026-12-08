package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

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

    @NotNull
    private String role;

    private String status;
    private Long tenantId;
    private LocalDateTime createdDate;

    /** Staff feature grants (ORG_ADMIN create/update). */
    private java.util.List<StaffFeatureGrantView> permissions;

}
