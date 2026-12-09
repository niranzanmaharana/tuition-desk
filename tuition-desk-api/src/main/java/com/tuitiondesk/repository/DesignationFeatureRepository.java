package com.tuitiondesk.repository;

import com.tuitiondesk.entity.DesignationFeature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DesignationFeatureRepository extends JpaRepository<DesignationFeature, Long> {
    List<DesignationFeature> findByDesignationId(Long designationId);

    @Modifying(clearAutomatically = true)
    @Query("delete from DesignationFeature df where df.designation.id = :designationId")
    void deleteByDesignationId(@Param("designationId") Long designationId);
}
