package com.dentalclinic.repository;

import com.dentalclinic.entity.StaffUser;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface StaffUserRepository extends JpaRepository<StaffUser, Long> {
    Optional<StaffUser> findByUsername(String username);
    boolean existsByUsername(String username);
    boolean existsByRole_RoleNameIgnoreCase(String roleName);
    long countByRole_RoleNameAndIsActiveTrue(String roleName);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from StaffUser s where s.id = :id")
    Optional<StaffUser> findLockedById(@Param("id") Long id);
    List<StaffUser> findByRole_RoleNameIgnoreCaseAndIsActiveTrue(String roleName);
}
