package com.tuitiondesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "entitlement_module")
public class EntitlementModule extends BaseEntity {

    @Column(name = "code", nullable = false, unique = true, length = 64)
    private String code;

    @Column(name = "name", nullable = false, length = 120)
    private String name;

    @Column(name = "description", length = 500)
    private String description;

    /** CORE or ADVANCED */
    @Column(name = "kind", nullable = false, length = 20)
    private String kind;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    /** When true, Platform Admin cannot disable this module for a tenant. */
    @Column(name = "always_on", nullable = false)
    private boolean alwaysOn = false;

    /** Default enabled state when granting to a new tenant. */
    @Column(name = "default_enabled", nullable = false)
    private boolean defaultEnabled = false;

    /** When false, module is hidden from Platform Admin configuration UI. */
    @Column(name = "platform_configurable", nullable = false)
    private boolean platformConfigurable = true;
}
