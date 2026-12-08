package com.tuitiondesk.view;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class EntitlementModuleView {
    private Long id;
    private String code;
    private String name;
    private String description;
    private String kind;
    private int sortOrder;
    private boolean active;
    private boolean alwaysOn;
    private boolean defaultEnabled;
    private boolean platformConfigurable;
    private Boolean enabled;
    private Integer seatLimit;
    private List<EntitlementFeatureView> features = new ArrayList<>();
}
