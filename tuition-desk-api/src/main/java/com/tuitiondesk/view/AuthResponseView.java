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
    private Long designationId;
    private String designationName;
    private String contactNumber;
    private String email;
    private String address;
    private Long tenantId;
    private String tenantCode;
    private String tenantName;
    private boolean hasLogo;
    private String logoUrl;
    private boolean hasPhoto;
    /** Public URL path for the photo, e.g. {@code /uploads/users/user-12.jpg}. */
    private String photoUrl;

    /** Feature codes the user may use (Org Admin = all entitled; Staff = granted). */
    private java.util.List<String> entitledFeatures = new java.util.ArrayList<>();

    /** Per-feature READ/WRITE access for the current user. */
    private java.util.Map<String, String> featureAccess = new java.util.LinkedHashMap<>();

}
