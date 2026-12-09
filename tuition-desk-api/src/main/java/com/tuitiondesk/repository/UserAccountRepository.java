package com.tuitiondesk.repository;

import com.tuitiondesk.entity.Role;
import com.tuitiondesk.entity.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    List<UserAccount> findByTenantIdOrderByUsernameAsc(Long tenantId);

    boolean existsByTenantIdAndStaffCodeIgnoreCase(Long tenantId, String staffCode);

    List<UserAccount> findByTenantIdAndRoleOrderByUsernameAsc(Long tenantId, Role role);

    long countByTenantIdAndRole(Long tenantId, Role role);

    boolean existsByTenantIdAndRole(Long tenantId, Role role);

    List<UserAccount> findByDesignationIdOrderByUsernameAsc(Long designationId);

    long countByDesignationId(Long designationId);

    List<UserAccount> findByTenantIdAndRoleAndStatusOrderByFullNameAscUsernameAsc(
            Long tenantId, Role role, String status);
}
