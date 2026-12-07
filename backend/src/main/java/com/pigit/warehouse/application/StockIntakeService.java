package com.pigit.warehouse.application;

import com.pigit.identity.IdentityApi;
import com.pigit.warehouse.domain.ImportBatch;
import com.pigit.warehouse.domain.ImportDetail;
import com.pigit.warehouse.infrastructure.ImportBatchJpaRepository;
import com.pigit.warehouse.infrastructure.ImportDetailJpaRepository;
import com.pigit.warehouse.infrastructure.InventoryRepository;
import com.pigit.warehouse.web.dto.request.StockIntakeLineRequest;
import com.pigit.warehouse.web.dto.request.StockIntakeRequest;
import com.pigit.warehouse.web.dto.response.StockIntakeResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class StockIntakeService {

    private final ImportBatchJpaRepository importBatchJpaRepository;
    private final ImportDetailJpaRepository importDetailJpaRepository;
    private final InventoryRepository inventoryRepository;
    private final WarehouseApiImpl warehouseApi;
    private final IdentityApi identityApi;

    public StockIntakeService(
            ImportBatchJpaRepository importBatchJpaRepository,
            ImportDetailJpaRepository importDetailJpaRepository,
            InventoryRepository inventoryRepository,
            WarehouseApiImpl warehouseApi,
            IdentityApi identityApi
    ) {
        this.importBatchJpaRepository = importBatchJpaRepository;
        this.importDetailJpaRepository = importDetailJpaRepository;
        this.inventoryRepository = inventoryRepository;
        this.warehouseApi = warehouseApi;
        this.identityApi = identityApi;
    }

    @Transactional
    public StockIntakeResponse intake(Long actorUserId, StockIntakeRequest body, String ip) {
        if (body.lines() == null || body.lines().isEmpty()) {
            throw new IllegalArgumentException("Phiếu nhập phải có ít nhất 1 dòng hàng.");
        }

        Long supplierId = body.supplierId() != null
                ? body.supplierId()
                : inventoryRepository.findDefaultSupplierId();
        LocalDate importDate = body.importDate() != null ? body.importDate() : LocalDate.now();
        String note = body.note() != null && !body.note().isBlank()
                ? body.note().trim()
                : "Nhập hàng từ nhà máy";

        ImportBatch batch = importBatchJpaRepository.save(new ImportBatch(importDate, supplierId, note, actorUserId));

        int totalBags = 0;
        for (StockIntakeLineRequest line : body.lines()) {
            LocalDate mfgDate = line.mfgDate() != null ? line.mfgDate() : LocalDate.now();

            ImportDetail detail = importDetailJpaRepository.save(new ImportDetail(
                    batch.getBatchId(),
                    line.productId(),
                    line.qty(),
                    line.unitCost(),
                    line.farmId(),
                    mfgDate
            ));

            warehouseApi.upsertInventory(line.productId(), line.farmId(), line.qty());
            inventoryRepository.recordMovement(
                    line.productId(),
                    line.farmId(),
                    line.qty(),
                    "IMPORT",
                    detail.getDetailId(),
                    null,
                    note,
                    actorUserId
            );

            totalBags += line.qty();
        }

        identityApi.audit(actorUserId, "STOCK_INTAKE", "import_batches", batch.getBatchId(), ip);
        return new StockIntakeResponse(
                batch.getBatchId(),
                totalBags,
                "Đã nhập thành công +" + totalBags + " bao vào kho!"
        );
    }
}
