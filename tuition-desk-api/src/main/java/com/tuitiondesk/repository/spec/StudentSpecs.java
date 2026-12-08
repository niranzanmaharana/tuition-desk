package com.tuitiondesk.repository.spec;

import com.tuitiondesk.entity.Enrollment;
import com.tuitiondesk.entity.Student;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

public final class StudentSpecs {

    private StudentSpecs() {
    }

    public static Specification<Student> tenantId(Long tenantId) {
        return (root, query, cb) -> cb.equal(root.get("tenant").get("id"), tenantId);
    }

    public static Specification<Student> activeUnlessIncluded(boolean includeInactive) {
        if (includeInactive) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> cb.equal(cb.upper(root.get("status")), "ACTIVE");
    }

    public static Specification<Student> nameContains(String name) {
        if (name == null || name.isBlank()) {
            return Specification.unrestricted();
        }
        String pattern = "%" + name.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("fullName")), pattern);
    }

    public static Specification<Student> enrollmentStatus(String enrollmentStatus) {
        if (enrollmentStatus == null || enrollmentStatus.isBlank() || "ALL".equalsIgnoreCase(enrollmentStatus)) {
            return Specification.unrestricted();
        }
        boolean enrolled = "ENROLLED".equalsIgnoreCase(enrollmentStatus);
        return (root, query, cb) -> {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Enrollment> enrollment = subquery.from(Enrollment.class);
            subquery.select(enrollment.get("student").get("id"));
            subquery.where(
                    cb.equal(enrollment.get("student").get("id"), root.get("id")),
                    cb.equal(cb.upper(enrollment.get("status")), "ACTIVE")
            );
            return enrolled ? cb.exists(subquery) : cb.not(cb.exists(subquery));
        };
    }

    public static Specification<Student> rollNumberEquals(Integer rollNumber) {
        if (rollNumber == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Enrollment> enrollment = subquery.from(Enrollment.class);
            subquery.select(enrollment.get("student").get("id"));
            subquery.where(
                    cb.equal(enrollment.get("student").get("id"), root.get("id")),
                    cb.equal(cb.upper(enrollment.get("status")), "ACTIVE"),
                    cb.equal(enrollment.get("rollNumber"), rollNumber)
            );
            return cb.exists(subquery);
        };
    }

    public static Specification<Student> joinedBetween(LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Enrollment> enrollment = subquery.from(Enrollment.class);
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            predicates.add(cb.equal(enrollment.get("student").get("id"), root.get("id")));
            predicates.add(cb.equal(cb.upper(enrollment.get("status")), "ACTIVE"));
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(enrollment.get("enrolledDate"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(enrollment.get("enrolledDate"), to));
            }
            subquery.select(enrollment.get("student").get("id"));
            subquery.where(predicates.toArray(jakarta.persistence.criteria.Predicate[]::new));
            return cb.exists(subquery);
        };
    }
}
