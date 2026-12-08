package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class OrgSettingsResponseView {
    private Long tenantId;
    private String name;
    private String code;
    private String address;
    private String city;
    private String email;
    private String contactNumber;
    private String website;
    private boolean hasLogo;
    private String logoUrl;

}
