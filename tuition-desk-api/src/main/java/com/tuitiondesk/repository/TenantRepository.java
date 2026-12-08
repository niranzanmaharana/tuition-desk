package com.tuitiondesk.repository;

import com.tuitiondesk.entity.Tenant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface TenantRepository extends JpaRepository<Tenant, Long> {
    Optional<Tenant> findByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCase(String code);

    @Query("SELECT t.code FROM Tenant t WHERE t.code IS NOT NULL")
    List<String> findAllCodes();
}
