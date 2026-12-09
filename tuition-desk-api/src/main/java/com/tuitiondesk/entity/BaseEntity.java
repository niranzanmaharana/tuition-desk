package com.tuitiondesk.entity;

import com.tuitiondesk.security.TenantContext;
import jakarta.persistence.Column;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * Shared identity and audit columns. id / created* / updated* are set only by
 * JPA lifecycle callbacks. {@code active} defaults to true on create unless set explicitly.
 */
@Getter
@MappedSuperclass
public abstract class BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Soft status flag (true/false → 1/0). Defaults to true when not provided on create.
     */
    @Setter
    @Column(name = "active", nullable = false)
    private Boolean active;

    @Column(name = "created_by", updatable = false)
    private Long createdBy;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_by")
    private Long updatedBy;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void applyCreateAudit() {
        if (this.active == null) {
            this.active = Boolean.TRUE;
        }
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        Long userId = currentUserId();
        this.createdBy = userId;
        this.updatedBy = userId;
    }

    @PreUpdate
    protected void applyUpdateAudit() {
        if (this.active == null) {
            this.active = Boolean.TRUE;
        }
        this.updatedAt = LocalDateTime.now();
        this.updatedBy = currentUserId();
    }

    private static Long currentUserId() {
        TenantContext.AuthPrincipal principal = TenantContext.get();
        return principal != null ? principal.userId() : null;
    }
}
