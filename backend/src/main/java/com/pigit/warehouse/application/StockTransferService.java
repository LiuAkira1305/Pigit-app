package com.pigit.warehouse.application;

import com.pigit.identity.IdentityApi;
import com.pigit.warehouse.infrastructure.InventoryRepository;
import com.pigit.warehouse.web.dto.request.StockTransferRequest;
import com.pigit.warehouse.web.dto.response.WarehouseActionResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    public WarehouseActionResponse transfer(Long actorUserId, StockTransferRequest body, String ip) {
        int qty = body.qty();
        if (qty <= 0) {
            throw new IllegalArgumentException("Số bao chuyển phải lớn hơn 0.");
        }

        inventoryRepository.recordMovement(
                body.productId(),
                null,
                -qty,
                "TRANSFER_OUT",
                null,
                null,
                "Xuất chuyển sang trại heo",
                actorUserId
        );
        inventoryRepository.recordMovement(
                body.productId(),
                body.farmId(),
                qty,
                "TRANSFER_IN",
                null,
                null,
                "Nhận cám từ kho cửa hàng",
                actorUserId
        );

        warehouseApi.upsertInventory(body.productId(), null, -qty);
        warehouseApi.upsertInventory(body.productId(), body.farmId(), qty);

        identityApi.audit(actorUserId, "STOCK_TRANSFER", "inventories", body.productId(), ip);
        return new WarehouseActionResponse("Đã chuyển " + qty + " bao cám về kho trại thành công!");
    }
}
