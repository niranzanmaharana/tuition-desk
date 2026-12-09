package com.tuitiondesk.repository;

import com.tuitiondesk.entity.FeePayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FeePaymentRepository extends JpaRepository<FeePayment, Long>, JpaSpecificationExecutor<FeePayment> {
    List<FeePayment> findByTenantIdOrderByPaymentDateDesc(Long tenantId);

    List<FeePayment> findByTenantIdAndStudentId(Long tenantId, Long studentId);

    Optional<FeePayment> findByIdAndTenantId(Long id, Long tenantId);

    @Query("SELECT fp FROM FeePayment fp WHERE fp.tenant.id = :tenantId AND fp.student.id = :studentId AND fp.paymentMonth = :paymentMonth ORDER BY fp.id ASC")
    List<FeePayment> findAllByTenantIdAndStudentIdAndPaymentMonth(
            @Param("tenantId") Long tenantId,
            @Param("studentId") Long studentId,
            @Param("paymentMonth") String paymentMonth);

    @Query("SELECT fp FROM FeePayment fp WHERE fp.tenant.id = :tenantId AND fp.paymentMonth = :month")
    List<FeePayment> findByTenantIdAndPaymentMonth(
            @Param("tenantId") Long tenantId,
            @Param("month") String month);

    @Query("SELECT fp FROM FeePayment fp WHERE fp.tenant.id = :tenantId AND (fp.paymentYear = :year OR fp.paymentMonth LIKE :yearPrefix)")
    List<FeePayment> findByTenantIdAndYear(
            @Param("tenantId") Long tenantId,
            @Param("year") Integer year,
            @Param("yearPrefix") String yearPrefix);

    long countByTenantId(Long tenantId);

    @Query("SELECT MAX(fp.paymentMonth) FROM FeePayment fp WHERE fp.tenant.id = :tenantId AND fp.student.id = :studentId AND fp.paymentMonth IS NOT NULL")
    Optional<String> findLatestPaymentMonth(
            @Param("tenantId") Long tenantId,
            @Param("studentId") Long studentId);
}
