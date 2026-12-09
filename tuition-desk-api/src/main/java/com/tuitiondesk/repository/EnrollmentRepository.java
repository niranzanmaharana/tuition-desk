package com.tuitiondesk.repository;

import com.tuitiondesk.entity.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {

    List<Enrollment> findByTenantIdOrderByEnrolledDateDesc(Long tenantId);

    List<Enrollment> findByTenantIdAndStudentIdOrderByEnrolledDateDesc(Long tenantId, Long studentId);

    List<Enrollment> findByTenantIdAndBatchIdOrderByRollNumberAscEnrolledDateAsc(Long tenantId, Long batchId);

    List<Enrollment> findByTenantIdAndStatusOrderByEnrolledDateDesc(Long tenantId, String status);

    Optional<Enrollment> findByIdAndTenantId(Long id, Long tenantId);

    Optional<Enrollment> findFirstByTenantIdAndStudentIdAndStatusOrderByEnrolledDateDesc(
            Long tenantId, Long studentId, String status);

    boolean existsByTenantIdAndStudentIdAndBatchId(Long tenantId, Long studentId, Long batchId);

    boolean existsByTenantIdAndStudentIdAndStatus(Long tenantId, Long studentId, String status);

    long countByTenantIdAndBatchIdAndStatus(Long tenantId, Long batchId, String status);

    @Query("SELECT COALESCE(MAX(e.rollNumber), 0) FROM Enrollment e WHERE e.batch.id = :batchId")
    Integer findMaxRollNumberByBatchId(@Param("batchId") Long batchId);

    @Query("SELECT e.student.id FROM Enrollment e WHERE e.tenant.id = :tenantId AND e.status = :status")
    List<Long> findStudentIdsByTenantIdAndStatus(@Param("tenantId") Long tenantId, @Param("status") String status);

    long countByTenantIdAndStatus(Long tenantId, String status);

    long countByTenantIdAndStatusAndEnrolledDateBetween(
            Long tenantId, String status, java.time.LocalDate startInclusive, java.time.LocalDate endInclusive);
}