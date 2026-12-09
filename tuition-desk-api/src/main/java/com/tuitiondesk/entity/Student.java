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

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "student")
public class Student extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tenant_id", nullable = false)
    private Tenant tenant;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "course_id")
    private Course course;

    @Column(name = "full_name", nullable = false)
    private String fullName;

    /** Lifetime institute registration number, e.g. {@code DCOA26S0001}. */
    @Column(name = "registration_number", length = 32)
    private String registrationNumber;

    @Column(name = "date_of_birth")
    private LocalDate dateOfBirth;

    @Column(name = "gender")
    private String gender;

    @Column(name = "parent_name")
    private String parentName;

    @Column(name = "contact_number")
    private String contactNumber;

    @Column(name = "email")
    private String email;

    @Column(name = "address", columnDefinition = "TEXT")
    private String address;

    @Column(name = "class_grade")
    private String classGrade;

    @Column(name = "registration_date")
    private LocalDate registrationDate;

    @Column(name = "status")
    private String status = "ACTIVE";

    /** Relative path under the upload folder, e.g. {@code students/student-12.jpg}. */
    @Column(name = "photo_path", length = 500)
    private String photoPath;

    public boolean hasPhoto() {
        return photoPath != null && !photoPath.isBlank();
    }
}
