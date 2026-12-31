package com.dentalclinic.repository;

import com.dentalclinic.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface RoleRepository extends JpaRepository<Role, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from Role r where r.roleName = 'ADMIN'")
    Optional<Role> lockAdminRole();
    Optional<Role> findByRoleName(String roleName);
}
