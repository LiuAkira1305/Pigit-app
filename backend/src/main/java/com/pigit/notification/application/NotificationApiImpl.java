package com.pigit.notification.application;

import com.pigit.notification.NotificationApi;
import org.springframework.stereotype.Service;

@Service
public class NotificationApiImpl implements NotificationApi {

    private final NotificationDispatchService dispatch;

    public NotificationApiImpl(NotificationDispatchService dispatch) {
        this.dispatch = dispatch;
    }

    @Override
    public void notifyAdmins(String type, String title, String refType, Long refId) {
        dispatch.notifyAdmins(type, title, refType, refId);
    }
}
