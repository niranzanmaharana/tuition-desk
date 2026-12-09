package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class EntitlementFeatureView {
    private Long id;
    private String code;
    private String name;
    private String description;
    private boolean defaultEnabled;
    private boolean assignableToStaff;
    private boolean supportsRead;
    private boolean supportsWrite;
    private String dependsOnFeatureCode;
    private int sortOrder;
    private boolean active;
    private boolean alwaysOn;
    private boolean platformConfigurable;
    /** Resolved for a tenant when returning tenant entitlements. */
    private Boolean enabled;
}
