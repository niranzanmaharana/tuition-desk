package com.tuitiondesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "enrollment",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_enrollment_tenant_student_batch",
                        columnNames = {"tenant_id", "student_id", "batch_id"}
                ),
                @UniqueConstraint(
                        name = "uk_enrollment_batch_roll",
                        columnNames = {"batch_id", "roll_number"}
                )
        }
)
public class Enrollment extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id", nullable = false)
    private Course course;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "batch_id", nullable = false)
    private Batch batch;

    /** Serial number within the batch, assigned at enrollment time. */
    @Column(name = "roll_number")
    private Integer rollNumber;

    @Column(name = "enrolled_date", nullable = false)
    private LocalDate enrolledDate;

    @Column(nullable = false)
    private String status = "ACTIVE";

    @PrePersist
    public void onCreate() {
        if (enrolledDate == null) {
            enrolledDate = LocalDate.now();
        }
        if (status == null) {
            status = "ACTIVE";
        }
    }
}
