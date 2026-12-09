package com.tuitiondesk.repository;

import com.tuitiondesk.entity.TenantModule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TenantModuleRepository extends JpaRepository<TenantModule, Long> {
    List<TenantModule> findByTenantId(Long tenantId);
    Optional<TenantModule> findByTenantIdAndModuleId(Long tenantId, Long moduleId);
    Optional<TenantModule> findByTenantIdAndModule_Code(Long tenantId, String moduleCode);
}
