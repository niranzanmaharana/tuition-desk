package com.tuitiondesk.repository;

import com.tuitiondesk.entity.TenantFeature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TenantFeatureRepository extends JpaRepository<TenantFeature, Long> {
    List<TenantFeature> findByTenantId(Long tenantId);
    Optional<TenantFeature> findByTenantIdAndFeatureId(Long tenantId, Long featureId);
    Optional<TenantFeature> findByTenantIdAndFeature_Code(Long tenantId, String featureCode);
}
