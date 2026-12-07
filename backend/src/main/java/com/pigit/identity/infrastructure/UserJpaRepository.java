package com.pigit.identity.infrastructure;

import com.pigit.identity.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserJpaRepository extends JpaRepository<User, Long> {

    @Query("""
            SELECT u FROM User u
            JOIN FETCH u.role
            WHERE u.phone = :identifier OR LOWER(u.email) = LOWER(:identifier)
            """)
    List<User> findByPhoneOrEmailWithRole(@Param("identifier") String identifier);
}
