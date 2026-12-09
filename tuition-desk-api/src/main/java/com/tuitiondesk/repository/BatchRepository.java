package com.tuitiondesk.repository;

import com.tuitiondesk.entity.Batch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface BatchRepository extends JpaRepository<Batch, Long>, JpaSpecificationExecutor<Batch> {

    List<Batch> findByTenantIdOrderByNameAsc(Long tenantId);

    List<Batch> findByTenantIdAndStatusOrderByNameAsc(Long tenantId, String status);

    List<Batch> findByTenantIdAndCourseIdOrderByNameAsc(Long tenantId, Long courseId);

    Optional<Batch> findByIdAndTenantId(Long id, Long tenantId);

    long countByCourseIdAndTenantId(Long courseId, Long tenantId);

    boolean existsByTenantIdAndCourseIdAndNameIgnoreCase(Long tenantId, Long courseId, String name);

    boolean existsByTenantIdAndCourseIdAndNameIgnoreCaseAndIdNot(Long tenantId, Long courseId, String name, Long id);

    boolean existsByTenantIdAndCourseIdAndCodeIgnoreCase(Long tenantId, Long courseId, String code);

    boolean existsByTenantIdAndCourseIdAndCodeIgnoreCaseAndIdNot(
            Long tenantId, Long courseId, String code, Long id);

    @Query("SELECT b.code FROM Batch b WHERE b.tenant.id = :tenantId AND b.course.id = :courseId AND b.code IS NOT NULL")
    List<String> findCodesByTenantIdAndCourseId(
            @Param("tenantId") Long tenantId, @Param("courseId") Long courseId);

    long countByTenantIdAndStatus(Long tenantId, String status);
}
