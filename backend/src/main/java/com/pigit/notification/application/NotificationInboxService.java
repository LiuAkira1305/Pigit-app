package com.pigit.notification.application;

import com.pigit.notification.domain.Notification;
import com.pigit.notification.infrastructure.NotificationJpaRepository;
import com.pigit.notification.web.dto.response.NotificationActionResponse;
import com.pigit.notification.web.dto.response.NotificationItemResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
public class NotificationInboxService {

    private final NotificationJpaRepository notificationJpaRepository;

    public NotificationInboxService(NotificationJpaRepository notificationJpaRepository) {
        this.notificationJpaRepository = notificationJpaRepository;
    }

    @Transactional(readOnly = true)
    public List<NotificationItemResponse> listForUser(Long userId) {
        return notificationJpaRepository.findTop25ByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public NotificationActionResponse markAllRead(Long userId) {
        notificationJpaRepository.markAllReadByUserId(userId, LocalDateTime.now(ZoneOffset.UTC));
        return new NotificationActionResponse("Đã đánh dấu đã đọc tất cả.");
    }

    @Transactional
    public NotificationActionResponse markOneRead(Long userId, Long notificationId) {
        notificationJpaRepository.markOneReadByIdAndUserId(notificationId, userId, LocalDateTime.now(ZoneOffset.UTC));
        return new NotificationActionResponse("Đã xem thông báo.");
    }

    private NotificationItemResponse toResponse(Notification notification) {
        return new NotificationItemResponse(
                notification.getNotificationId(),
                notification.getType(),
                notification.getTitle(),
                notification.getRefType(),
                notification.getRefId(),
                notification.getIsRead(),
                notification.getCreatedAt()
        );
    }
}
