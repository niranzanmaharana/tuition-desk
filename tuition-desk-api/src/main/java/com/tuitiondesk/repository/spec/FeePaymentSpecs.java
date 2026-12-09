package com.tuitiondesk.repository.spec;

import com.tuitiondesk.entity.FeePayment;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

public final class FeePaymentSpecs {

    private FeePaymentSpecs() {
    }

    public static Specification<FeePayment> tenantId(Long tenantId) {
        return (root, query, cb) -> cb.equal(root.get("tenant").get("id"), tenantId);
    }

    public static Specification<FeePayment> studentNameContains(String name) {
        if (name == null || name.isBlank()) {
            return Specification.unrestricted();
        }
        String pattern = "%" + name.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("student").get("fullName")), pattern);
    }

    public static Specification<FeePayment> receiptContains(String receipt) {
        if (receipt == null || receipt.isBlank()) {
            return Specification.unrestricted();
        }
        String pattern = "%" + receipt.trim().toLowerCase() + "%";
        return (root, query, cb) -> cb.like(cb.lower(root.get("receiptNumber")), pattern);
    }

    public static Specification<FeePayment> paymentMonthEquals(String month) {
        if (month == null || month.isBlank()) {
            return Specification.unrestricted();
        }
        return (root, query, cb) -> cb.equal(root.get("paymentMonth"), month.trim());
    }

    public static Specification<FeePayment> paymentDateBetween(LocalDate from, LocalDate to) {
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
