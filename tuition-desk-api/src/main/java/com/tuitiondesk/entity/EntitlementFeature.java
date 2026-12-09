package com.tuitiondesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "entitlement_feature")
public class EntitlementFeature extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "module_id", nullable = false)
    private EntitlementModule module;

    @Column(name = "code", nullable = false, unique = true, length = 64)
    private String code;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "default_enabled", nullable = false)
    private boolean defaultEnabled = true;

    @Column(name = "assignable_to_staff", nullable = false)
    private boolean assignableToStaff = true;

    @Column(name = "supports_read", nullable = false)
    private boolean supportsRead = true;

    @Column(name = "supports_write", nullable = false)
    private boolean supportsWrite = true;

    @Column(name = "depends_on_feature_code", length = 64)
    private String dependsOnFeatureCode;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    /** When true, feature stays on while its module is enabled. */
    @Column(name = "always_on", nullable = false)
    private boolean alwaysOn = false;

    /** When false, feature is hidden from Platform Admin toggles. */
    @Column(name = "platform_configurable", nullable = false)
    private boolean platformConfigurable = true;
}
