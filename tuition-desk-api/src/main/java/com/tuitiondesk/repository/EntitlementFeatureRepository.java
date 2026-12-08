package com.tuitiondesk.repository;

import com.tuitiondesk.entity.EntitlementFeature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EntitlementFeatureRepository extends JpaRepository<EntitlementFeature, Long> {
    Optional<EntitlementFeature> findByCode(String code);
    List<EntitlementFeature> findByModuleIdOrderBySortOrderAsc(Long moduleId);
    List<EntitlementFeature> findAllByOrderBySortOrderAsc();
}
