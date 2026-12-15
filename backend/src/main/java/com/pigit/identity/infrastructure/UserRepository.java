package com.pigit.identity.infrastructure;

import com.pigit.identity.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    @Query("""
            SELECT u FROM User u JOIN FETCH u.role
            WHERE u.phone = :identifier OR LOWER(u.email) = LOWER(:identifier)
            """)
    Optional<User> findByPhoneOrEmailIgnoreCase(@Param("identifier") String identifier);

    @Query("SELECT u FROM User u JOIN FETCH u.role ORDER BY u.role.roleId ASC, u.userId ASC")
    List<User> findAllWithRoleOrdered();

    boolean existsByRole_RoleCode(String roleCode);

    boolean existsByRole_RoleCodeAndUserIdNot(String roleCode, Long excludeUserId);

    boolean existsByPhone(String phone);

    boolean existsByPhoneAndUserIdNot(String phone, Long excludeUserId);
}
