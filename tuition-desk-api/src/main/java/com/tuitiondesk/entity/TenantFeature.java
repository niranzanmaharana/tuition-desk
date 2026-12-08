package com.tuitiondesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "tenant_feature", uniqueConstraints = @UniqueConstraint(columnNames = {"tenant_id", "feature_id"}))
public class TenantFeature extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "feature_id", nullable = false)
    private EntitlementFeature feature;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;

    @Column(name = "notes", length = 500)
    private String notes;

    @Column(name = "granted_by_user_id")
    private Long grantedByUserId;
}
