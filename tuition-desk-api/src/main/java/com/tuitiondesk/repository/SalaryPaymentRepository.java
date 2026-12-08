package com.tuitiondesk.repository;

import com.tuitiondesk.entity.SalaryPayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SalaryPaymentRepository extends JpaRepository<SalaryPayment, Long>, JpaSpecificationExecutor<SalaryPayment> {

    List<SalaryPayment> findByTenantIdOrderByPaymentDateDesc(Long tenantId);

    List<SalaryPayment> findByTenantIdAndTeacherIdOrderByPaymentMonthDesc(Long tenantId, Long teacherId);

    List<SalaryPayment> findByTenantIdAndTeacherId(Long tenantId, Long teacherId);

    Optional<SalaryPayment> findByIdAndTenantId(Long id, Long tenantId);

    @Query("""
            SELECT sp FROM SalaryPayment sp
            WHERE sp.tenant.id = :tenantId
              AND sp.teacher.id = :teacherId
              AND sp.paymentMonth = :paymentMonth
            ORDER BY sp.id ASC
            """)
    List<SalaryPayment> findAllByTenantIdAndTeacherIdAndPaymentMonth(
            @Param("tenantId") Long tenantId,
            @Param("teacherId") Long teacherId,
            @Param("paymentMonth") String paymentMonth);

    @Query("""
            SELECT MAX(sp.paymentMonth) FROM SalaryPayment sp
            WHERE sp.tenant.id = :tenantId
              AND sp.teacher.id = :teacherId
              AND sp.paymentMonth IS NOT NULL
            """)
    Optional<String> findLatestPaymentMonth(
            @Param("tenantId") Long tenantId,
            @Param("teacherId") Long teacherId);
}
