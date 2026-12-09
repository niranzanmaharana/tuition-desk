package com.tuitiondesk.repository.spec;

import com.tuitiondesk.entity.SalaryPayment;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

public final class SalaryPaymentSpecs {

    private SalaryPaymentSpecs() {
    }

    public static Specification<SalaryPayment> tenantId(Long tenantId) {
        return (root, query, cb) -> cb.equal(root.get("tenant").get("id"), tenantId);
    }

    public static Specification<SalaryPayment> staffNameContains(String name) {
        if (name == null || name.isBlank()) {
            return Specification.unrestricted();
        }
        String pattern = "%" + name.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("staffUser").get("fullName")), pattern);
    }

    public static Specification<SalaryPayment> referenceContains(String reference) {
        if (reference == null || reference.isBlank()) {
            return Specification.unrestricted();
        }
        String pattern = "%" + reference.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("referenceNumber")), pattern);
    }

    public static Specification<SalaryPayment> paymentMonthEquals(String month) {
        if (month == null || month.isBlank()) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> cb.equal(root.get("paymentMonth"), month.trim());
    }

    public static Specification<SalaryPayment> paymentDateBetween(LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> {
            if (from != null && to != null) {
                return cb.between(root.get("paymentDate"), from, to);
            }
            if (from != null) {
                return cb.greaterThanOrEqualTo(root.get("paymentDate"), from);
            }
            return cb.lessThanOrEqualTo(root.get("paymentDate"), to);
        };
    }
}
