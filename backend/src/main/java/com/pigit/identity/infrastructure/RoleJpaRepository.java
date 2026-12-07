package com.pigit.identity.infrastructure;

import com.pigit.identity.domain.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface RoleJpaRepository extends JpaRepository<Role, Byte> {

    Optional<Role> findByRoleCode(String roleCode);
}
