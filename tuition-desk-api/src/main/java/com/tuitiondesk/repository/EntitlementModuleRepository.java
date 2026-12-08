package com.tuitiondesk.repository;

import com.tuitiondesk.entity.EntitlementModule;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EntitlementModuleRepository extends JpaRepository<EntitlementModule, Long> {
    Optional<EntitlementModule> findByCode(String code);
    List<EntitlementModule> findAllByOrderBySortOrderAsc();
}
