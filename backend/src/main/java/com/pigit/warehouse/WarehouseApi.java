package com.pigit.warehouse;

public interface WarehouseApi {

    void issueForSale(Long orderId, Long productId, int qty, Long actorUserId);

    void issueForFeed(Long orderId, Long productId, int qty, Long farmId, Long actorUserId, String note);

    void issueForFeedUsage(Long feedUsageId, Long productId, int bags, Long farmId, Long actorUserId);
}