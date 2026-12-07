package com.pigit.warehouse.application;

import com.pigit.identity.IdentityApi;
import com.pigit.warehouse.infrastructure.InventoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class StockTransferService {

    private final InventoryRepository inventoryRepository;
    private final WarehouseApiImpl warehouseApi;
    private final IdentityApi identityApi;

    public StockTransferService(InventoryRepository inventoryRepository, WarehouseApiImpl warehouseApi, IdentityApi identityApi) {
        this.inventoryRepository = inventoryRepository;
        this.warehouseApi = warehouseApi;
        this.identityApi = identityApi;
    }

    @Transactional
    public Map<String, Object> transfer(Long actorUserId, Map<String, Object> body, String ip) {
        Long productId = ((Number) body.get("productId")).longValue();
        Long toFarmId = ((Number) body.get("farmId")).longValue();
        int qty = ((Number) body.get("qty")).intValue();
        if (qty <= 0) {
            throw new IllegalArgumentException("Số bao chuyển phải lớn hơn 0.");
        }

        inventoryRepository.recordMovement(productId, null, -qty, "TRANSFER_OUT", null, null, "Xuất chuyển sang trại heo", actorUserId);
        inventoryRepository.recordMovement(productId, toFarmId, qty, "TRANSFER_IN", null, null, "Nhận cám từ kho cửa hàng", actorUserId);

        warehouseApi.upsertInventory(productId, null, -qty);
        warehouseApi.upsertInventory(productId, toFarmId, qty);

        identityApi.audit(actorUserId, "STOCK_TRANSFER", "inventories", productId, ip);
        return Map.of("message", "Đã chuyển " + qty + " bao cám về kho trại thành công!");
    }
}