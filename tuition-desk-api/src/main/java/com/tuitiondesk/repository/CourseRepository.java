package com.tuitiondesk.repository;

import com.tuitiondesk.entity.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long>, JpaSpecificationExecutor<Course> {

    List<Course> findByTenantIdOrderByNameAsc(Long tenantId);

    List<Course> findByTenantIdAndStatusOrderByNameAsc(Long tenantId, String status);

    Optional<Course> findByIdAndTenantId(Long id, Long tenantId);

    boolean existsByTenantIdAndNameIgnoreCase(Long tenantId, String name);

    boolean existsByTenantIdAndNameIgnoreCaseAndIdNot(Long tenantId, String name, Long id);

    boolean existsByTenantIdAndCodeIgnoreCase(Long tenantId, String code);

    boolean existsByTenantIdAndCodeIgnoreCaseAndIdNot(Long tenantId, String code, Long id);

    @Query("SELECT c.code FROM Course c WHERE c.tenant.id = :tenantId AND c.code IS NOT NULL")
    List<String> findCodesByTenantId(@Param("tenantId") Long tenantId);

    long countByTenantIdAndStatus(Long tenantId, String status);
}
