package com.pigit.identity.application;

import com.pigit.identity.IdentityApi;
import com.pigit.identity.domain.User;
import com.pigit.identity.infrastructure.SecurityAuditService;
import com.pigit.identity.infrastructure.UserRepository;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class IdentityApiImpl implements IdentityApi {

    private final UserRepository userRepository;
    private final SecurityAuditService securityAuditService;

    public IdentityApiImpl(UserRepository userRepository, SecurityAuditService securityAuditService) {
        this.userRepository = userRepository;
        this.securityAuditService = securityAuditService;
    }

    @Override
    public void audit(Long userId, String action, String table, Long recordId, String ip) {
        securityAuditService.log(userId, action, table, recordId, ip);
    }

    @Override
    public void audit(
            Long userId,
            String action,
            String table,
            Long recordId,
            Object oldValues,
            Object newValues,
            String ip
    ) {
        securityAuditService.log(userId, action, table, recordId, oldValues, newValues, ip);
    }

    @Override
    public boolean isShipper(Long userId) {
        if (userId == null) {
            return false;
        }
        return userRepository.findById(userId)
                .map(u -> u.isActive() && "SHIPPER".equals(u.getRole().getRoleCode()))
                .orElse(false);
    }

    @Override
    public boolean userExists(Long userId) {
        return userId != null && userRepository.existsById(userId);
    }

    @Override
    public Optional<IdentityApi.UserView> findUser(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return userRepository.findById(id).map(IdentityApiImpl::toView);
    }

    @Override
    public List<Long> listAdminUserIds() {
        return userRepository.findAllWithRoleOrdered().stream()
                .filter(u -> u.isActive() && "ADMIN".equals(u.getRole().getRoleCode()))
                .map(User::getUserId)
                .toList();
    }

    @Override
    public List<UserView> listUsersByRole(String roleCode) {
        if (roleCode == null || roleCode.isBlank()) {
            return List.of();
        }
        String code = roleCode.trim().toUpperCase();
        return userRepository.findAllWithRoleOrdered().stream()
                .filter(u -> u.isActive() && code.equals(u.getRole().getRoleCode()))
                .map(IdentityApiImpl::toView)
                .toList();
    }

    @Override
    public Map<Long, UserView> findUsersByIds(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, UserView> result = new HashMap<>();
        for (User u : userRepository.findAllById(userIds)) {
            result.put(u.getUserId(), toView(u));
        }
        return result;
    }

    private static IdentityApi.UserView toView(User u) {
        return new IdentityApi.UserView(
                u.getUserId(),
                u.getFullName(),
                u.getPhone(),
                u.getEmail(),
                u.getRole().getRoleCode(),
                u.getRole().getRoleName(),
                u.isActive()
        );
    }
}
