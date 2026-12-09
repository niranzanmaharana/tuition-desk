package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

@Getter
@Setter
@NoArgsConstructor
public class UpdateProfileRequestView {

    /** Used by Org Admin / Platform Admin only; ignored for Staff. */
    @Size(max = 100)
    private String firstName;

    @Size(max = 100)
    private String lastName;

    @Size(max = 50)
    private String contactNumber;

    @Email
    @Size(max = 255)
    private String email;

    @Size(max = 2000)
    private String address;

}
