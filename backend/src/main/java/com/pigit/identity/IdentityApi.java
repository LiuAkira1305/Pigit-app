package com.pigit.identity;

import java.util.Optional;

public interface IdentityApi {

    void audit(Long userId, String action, String table, Long recordId, String ip);

    boolean isShipper(Long userId);

    boolean userExists(Long userId);

    Optional<UserView> findUser(Long id);

    record UserView(
            Long userId,
            String fullName,
            String phone,
            String email,
            String roleCode,
            String roleName,
            boolean active
    ) {}
}