package com.tuitiondesk.repository;

import com.tuitiondesk.entity.Designation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DesignationRepository extends JpaRepository<Designation, Long> {
    List<Designation> findByTenantIdOrderByNameAsc(Long tenantId);

    List<Designation> findByTenantIdAndStatusOrderByNameAsc(Long tenantId, String status);

    Optional<Designation> findByIdAndTenantId(Long id, Long tenantId);

    boolean existsByTenantIdAndNameIgnoreCase(Long tenantId, String name);

    boolean existsByTenantIdAndNameIgnoreCaseAndIdNot(Long tenantId, String name, Long id);
}
