package com.tuitiondesk.repository;

import com.tuitiondesk.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface StudentRepository extends JpaRepository<Student, Long>, JpaSpecificationExecutor<Student> {
    List<Student> findByTenantIdOrderByFullNameAsc(Long tenantId);

    List<Student> findByTenantIdAndStatus(Long tenantId, String status);

    Optional<Student> findByIdAndTenantId(Long id, Long tenantId);

    boolean existsByTenantIdAndRegistrationNumberIgnoreCase(Long tenantId, String registrationNumber);

    long countByTenantIdAndStatus(Long tenantId, String status);

    long countByTenantIdAndStatusAndRegistrationDateBetween(
            Long tenantId, String status, LocalDate startInclusive, LocalDate endInclusive);
}
