package com.tuitiondesk.repository;

import com.tuitiondesk.entity.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long>, JpaSpecificationExecutor<Subject> {

    List<Subject> findByTenantIdOrderByNameAsc(Long tenantId);

    List<Subject> findByTenantIdAndStatusOrderByNameAsc(Long tenantId, String status);

    List<Subject> findByTenantIdAndNameContainingIgnoreCaseOrderByNameAsc(Long tenantId, String name);

    List<Subject> findByTenantIdAndStatusAndNameContainingIgnoreCaseOrderByNameAsc(
            Long tenantId, String status, String name);

    Optional<Subject> findByIdAndTenantId(Long id, Long tenantId);

    Optional<Subject> findByTenantIdAndNameIgnoreCase(Long tenantId, String name);

    List<Subject> findByTenantIdAndIdIn(Long tenantId, Iterable<Long> ids);

    boolean existsByTenantIdAndNameIgnoreCase(Long tenantId, String name);

    boolean existsByTenantIdAndNameIgnoreCaseAndIdNot(Long tenantId, String name, Long id);
}
