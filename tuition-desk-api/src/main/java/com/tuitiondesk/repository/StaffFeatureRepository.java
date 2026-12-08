package com.tuitiondesk.repository;

import com.tuitiondesk.entity.StaffFeature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StaffFeatureRepository extends JpaRepository<StaffFeature, Long> {
    List<StaffFeature> findByUserId(Long userId);
    List<StaffFeature> findByTenantIdAndUserId(Long tenantId, Long userId);
    Optional<StaffFeature> findByUserIdAndFeatureId(Long userId, Long featureId);

    @Modifying(clearAutomatically = true)
    @Query("delete from StaffFeature sf where sf.user.id = :userId")
    void deleteByUserId(@Param("userId") Long userId);
}
