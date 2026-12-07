package com.pigit.notification.application;

import com.pigit.notification.NotificationApi;
import com.pigit.notification.infrastructure.NotificationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationApiImpl implements NotificationApi {

    private final NotificationRepository notificationRepository;

    public NotificationApiImpl(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Override
    @Transactional
    public void notifyAdmins(String type, String title, String refType, Long refId) {
        notificationRepository.insertForActiveAdmins(type, title, refType, refId);
    }
}
