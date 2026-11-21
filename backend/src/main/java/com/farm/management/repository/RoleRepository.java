package com.farm.management.repository;

import com.farm.management.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Byte> {
    Optional<Role> findByRoleCode(String roleCode);
}
