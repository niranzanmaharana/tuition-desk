package com.tuitiondesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "course",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_course_tenant_name", columnNames = {"tenant_id", "name"}),
                @UniqueConstraint(name = "uk_course_tenant_code", columnNames = {"tenant_id", "code"})
        }
)
public class Course extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @Column(nullable = false)
    private String name;

    @Column(name = "code", length = 40)
    private String code;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "class_grade")
    private String classGrade;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "course_subject",
            joinColumns = @JoinColumn(name = "course_id"),
            inverseJoinColumns = @JoinColumn(name = "subject_id")
    )
    private Set<Subject> subjects = new HashSet<>();

    /** MONTHLY or YEARLY */
    @Column(name = "fee_type", nullable = false)
    private String feeType = "MONTHLY";

    @Column(name = "fee_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal feeAmount;

    @Column(name = "duration_months")
    private Integer durationMonths;

    @Column(nullable = false)
    private String status = "ACTIVE";

    @PrePersist
    public void onCreate() {
        if (status == null) {
            status = "ACTIVE";
        }
        if (feeType == null) {
            feeType = "MONTHLY";
        }
    }

    public void setSubjects(Set<Subject> subjects) {
        this.subjects = subjects != null ? subjects : new HashSet<>();
    }
}
