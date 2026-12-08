package com.tuitiondesk.repository.spec;

import com.tuitiondesk.entity.Teacher;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

public final class TeacherSpecs {

    private TeacherSpecs() {
    }

    public static Specification<Teacher> tenantId(Long tenantId) {
        return (root, query, cb) -> cb.equal(root.get("tenant").get("id"), tenantId);
    }

    public static Specification<Teacher> activeUnlessIncluded(boolean includeInactive) {
        if (includeInactive) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> cb.equal(cb.upper(root.get("status")), "ACTIVE");
    }

    public static Specification<Teacher> nameContains(String name) {
        if (name == null || name.isBlank()) {
            return Specification.unrestricted();
        }
        String pattern = "%" + name.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("fullName")), pattern);
    }

    public static Specification<Teacher> joinedBetween(LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> {
            if (from != null && to != null) {
                return cb.between(root.get("joinDate"), from, to);
            }
            if (from != null) {
                return cb.greaterThanOrEqualTo(root.get("joinDate"), from);
            }
            return cb.lessThanOrEqualTo(root.get("joinDate"), to);
        };
    }
}
