package com.tuitiondesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "user_account")
public class UserAccount extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id")
    private Tenant tenant;

    @Column(nullable = false, unique = true, length = 100)
    private String username;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(name = "full_name")
    private String fullName;

    /** Lifetime institute staff code, e.g. {@code PROD26E0001}. Null for platform users. */
    @Column(name = "staff_code", length = 32)
    private String staffCode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, columnDefinition = "VARCHAR(30)")
    private Role role;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "photo_path", length = 500)
    private String photoPath;

    /** Staff permission template; null for PLATFORM_ADMIN / ORG_ADMIN. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "designation_id")
    private Designation designation;

    @Column(name = "contact_number")
    private String contactNumber;

    @Column(name = "email")
    private String email;

    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    @Column(name = "join_date")
    private LocalDate joinDate;

    @Column(name = "qualification", columnDefinition = "TEXT")
    private String qualification;

    @Column(name = "monthly_salary", precision = 12, scale = 2)
    private BigDecimal monthlySalary;

    public boolean hasPhoto() {
        return photoPath != null && !photoPath.isBlank();
    }

    @PrePersist
    public void onCreate() {
        if (status == null) {
            status = "ACTIVE";
        }
    }
}
