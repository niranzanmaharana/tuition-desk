package com.tuitiondesk.repository.spec;

import org.springframework.data.jpa.domain.Specification;

public final class StatusEntitySpecs {

    private StatusEntitySpecs() {
    }

    public static <T> Specification<T> tenantId(Long tenantId) {
        return (root, query, cb) -> cb.equal(root.get("tenant").get("id"), tenantId);
    }

    public static <T> Specification<T> activeUnlessIncluded(boolean includeInactive) {
        if (includeInactive) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> cb.equal(cb.upper(root.get("status")), "ACTIVE");
    }

    public static <T> Specification<T> nameContains(String name) {
        if (name == null || name.isBlank()) {
            return Specification.unrestricted();
        }
        String pattern = "%" + name.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("name")), pattern);
    }

    public static <T> Specification<T> codeContains(String code) {
        if (code == null || code.isBlank()) {
            return Specification.unrestricted();
        }
        String pattern = "%" + code.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("code")), pattern);
    }

    public static <T> Specification<T> courseIdEquals(Long courseId) {
        if (courseId == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> cb.equal(root.get("course").get("id"), courseId);
    }
}
