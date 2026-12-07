package com.pigit.notification;

public interface NotificationApi {

    void notifyAdmins(String type, String title, String refType, Long refId);
}