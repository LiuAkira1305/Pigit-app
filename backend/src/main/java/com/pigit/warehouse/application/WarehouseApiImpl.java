package com.pigit.warehouse.application;

import com.pigit.warehouse.WarehouseApi;
import com.pigit.warehouse.infrastructure.InventoryRepository;
import org.springframework.stereotype.Service;

@Service
public class WarehouseApiImpl implements WarehouseApi {

    private final InventoryRepository inventoryRepository;

    public WarehouseApiImpl(InventoryRepository inventoryRepository) {
        this.inventoryRepository = inventoryRepository;
    }

    @Override
    public void issueForSale(Long orderId, Long productId, int qty, Long actorUserId) {
        inventoryRepository.recordMovement(
                productId, null, -qty, "SALE", null, orderId, "Giao hàng thành công tận trại", actorUserId
        );
        inventoryRepository.deductHomeStock(productId, qty);
    }

    @Override
    public void issueForFeed(Long orderId, Long productId, int qty, Long farmId, Long actorUserId, String note) {
        inventoryRepository.recordMovement(productId, farmId, -qty, "FEED_ISSUE", null, orderId, note, actorUserId);
        inventoryRepository.upsertInventory(productId, farmId, -qty);
    }

    @Override
    public void issueForFeedUsage(Long feedUsageId, Long productId, int bags, Long farmId, Long actorUserId) {
        inventoryRepository.recordFeedIssue(feedUsageId, productId, farmId, bags, actorUserId);
        inventoryRepository.deductFeedStock(productId, farmId, bags);
    }

    public void upsertInventory(Long productId, Long farmId, int delta) {
        inventoryRepository.upsertInventory(productId, farmId, delta);
    }
}