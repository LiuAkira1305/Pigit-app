package com.pigit.sales;

import java.util.Map;

public interface SalesApi {

    Long createPhoneOrder(Long actorUserId, Map<String, Object> body, String ip);

    void recordDelivered(Long orderId, Long actorUserId);

    void markDelivering(Long orderId);

    void markMismatch(Long orderId, int deliveredQty, String note);

    void markFailed(Long orderId);

    void finalizeMismatchDelivery(Long orderId);

    OrderSnapshot getOrder(Long orderId);
}