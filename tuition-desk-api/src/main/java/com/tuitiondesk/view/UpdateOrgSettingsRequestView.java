package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Getter
@Setter
@NoArgsConstructor
public class UpdateOrgSettingsRequestView {

    @NotBlank
    @Size(max = 255)
    private String name;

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

}
