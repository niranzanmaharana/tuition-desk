package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AuthResponseView {

    private String token;
    private Long userId;
    private String username;
    private String fullName;
    private String role;
    private Long tenantId;
    private String tenantCode;
    private String tenantName;
    private boolean hasLogo;
    private String logoUrl;

}
