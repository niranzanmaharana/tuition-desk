package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class TenantView {

    private Long id;

    @NotBlank
    @Size(max = 255)
    private String name;

    /** Auto-generated on create (alphanumeric prefix + 4-digit serial). */
    @Size(max = 64)
    private String code;

    private String status;

    @Size(max = 500)
    private String address;

    @Size(max = 120)
    private String city;

    @Email
    @Size(max = 180)
    private String email;

    @Size(max = 40)
    private String contactNumber;

    @Size(max = 255)
    private String website;

    private boolean hasLogo;
    /** Public URL path for the logo file, e.g. {@code /uploads/logos/tenant-1.png}. */
    private String logoUrl;
    /** Number of ORG_ADMIN users for this tenant. */
    private long adminCount;
    private LocalDateTime createdDate;

}
