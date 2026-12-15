package com.pigit.warehouse.application;

import com.pigit.identity.IdentityApi;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.time.BusinessClock;
import com.pigit.warehouse.domain.ImportBatch;
import com.pigit.warehouse.domain.ImportDetail;
import com.pigit.warehouse.domain.StockMovement;
import com.pigit.warehouse.infrastructure.*;
import com.pigit.warehouse.web.dto.WarehouseDtos.StockIntakeLineRequest;
import com.pigit.warehouse.web.dto.WarehouseDtos.StockIntakeRequest;
import com.pigit.warehouse.web.dto.WarehouseDtos.StockIntakeResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

@Service
public class StockIntakeService {

    private final ImportBatchJpaRepository importBatchRepository;
    private final ImportDetailJpaRepository importDetailRepository;
    private final StockMovementJpaRepository stockMovementRepository;
    private final SupplierJpaRepository supplierRepository;
    private final ProductJpaRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final IdentityApi identityApi;
    private final BusinessClock clock;

    public StockIntakeService(
            ImportBatchJpaRepository importBatchRepository,
            ImportDetailJpaRepository importDetailRepository,
            StockMovementJpaRepository stockMovementRepository,
            SupplierJpaRepository supplierRepository,
            ProductJpaRepository productRepository,
            InventoryRepository inventoryRepository,
            IdentityApi identityApi,
            BusinessClock clock
    ) {
        this.importBatchRepository = importBatchRepository;
        this.importDetailRepository = importDetailRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.supplierRepository = supplierRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.identityApi = identityApi;
        this.clock = clock;
    }

    @Transactional
    public StockIntakeResponse intake(Long actorUserId, StockIntakeRequest req, String ip) {
        if (!supplierRepository.existsById(req.supplierId())) {
            throw BusinessException.notFound("Không tìm thấy nhà cung cấp #" + req.supplierId());
        }
        LocalDate importDate = req.importDate() != null ? req.importDate() : clock.today();
        String note = (req.note() != null && !req.note().isBlank()) ? req.note().trim() : "Nhập hàng từ nhà máy";
        Instant now = clock.now();

        ImportBatch batch = importBatchRepository.saveAndFlush(
                ImportBatch.create(importDate, req.supplierId(), note, actorUserId, now)
        );

        int totalBags = 0;
        for (StockIntakeLineRequest line : req.lines()) {
            if (productRepository.findByProductIdAndActiveTrue(line.productId()).isEmpty()) {
                throw BusinessException.notFound("Không tìm thấy sản phẩm đang hoạt động #" + line.productId());
            }
            LocalDate mfgDate = line.mfgDate() != null ? line.mfgDate() : clock.today();
            ImportDetail detail = importDetailRepository.saveAndFlush(ImportDetail.create(
                    batch.getBatchId(),
                    line.productId(),
                    line.qty(),
                    line.unitCost(),
                    line.farmId(),
                    mfgDate
            ));

            inventoryRepository.addInventory(line.productId(), line.farmId(), line.qty());
            stockMovementRepository.save(StockMovement.forImport(
                    line.productId(),
                    line.farmId(),
                    line.qty(),
                    detail.getDetailId(),
                    note,
                    actorUserId,
                    now
            ));
            totalBags += line.qty();
        }

        identityApi.audit(actorUserId, "STOCK_INTAKE", "import_batches", batch.getBatchId(),
                null, Map.of("supplierId", req.supplierId(), "totalBags", totalBags), ip);
        return new StockIntakeResponse(batch.getBatchId(), totalBags, "Đã nhập thành công +" + totalBags + " bao vào kho!");
    }
}
