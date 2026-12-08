package com.tuitiondesk.repository;

import com.tuitiondesk.entity.Teacher;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TeacherRepository extends JpaRepository<Teacher, Long>, JpaSpecificationExecutor<Teacher> {

    List<Teacher> findByTenantIdOrderByFullNameAsc(Long tenantId);

    List<Teacher> findByTenantIdAndStatusOrderByFullNameAsc(Long tenantId, String status);

    Optional<Teacher> findByIdAndTenantId(Long id, Long tenantId);
}
