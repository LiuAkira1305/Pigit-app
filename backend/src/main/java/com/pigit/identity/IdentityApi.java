package com.pigit.identity;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface IdentityApi {

    void audit(Long userId, String action, String table, Long recordId, String ip);

    default void audit(
            Long userId,
            String action,
            String table,
            Long recordId,
            Object oldValues,
            Object newValues,
            String ip
    ) {
        audit(userId, action, table, recordId, ip);
    }

    boolean isShipper(Long userId);

    boolean userExists(Long userId);

    Optional<UserView> findUser(Long id);

    List<Long> listAdminUserIds();

    List<UserView> listUsersByRole(String roleCode);

    Map<Long, UserView> findUsersByIds(Collection<Long> userIds);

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
