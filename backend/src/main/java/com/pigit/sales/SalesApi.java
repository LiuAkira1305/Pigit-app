package com.pigit.sales;

import java.util.List;
import java.util.Map;

public interface SalesApi {

    Long createPhoneOrder(Long actorUserId, Map<String, Object> body, String ip);

    OrderSnapshot recordDelivered(Long orderId);

    void markDelivering(Long orderId);

    OrderSnapshot markMismatch(Long orderId, Map<Long, Integer> deliveredByProductId, String note);

    void markFailed(Long orderId);

    OrderSnapshot finalizeMismatchDelivery(Long orderId);

    OrderSnapshot getOrder(Long orderId);

    List<OrderSnapshot> listOrdersByStatuses(List<String> statuses);

    List<OrderSnapshot> listOrdersForCustomer(Long customerId);
}
