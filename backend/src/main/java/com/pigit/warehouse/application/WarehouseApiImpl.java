package com.pigit.warehouse.application;

import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shared.time.BusinessClock;
import com.pigit.warehouse.WarehouseApi;
import com.pigit.warehouse.domain.Product;
import com.pigit.warehouse.domain.StockMovement;
import com.pigit.warehouse.infrastructure.InventoryRepository;
import com.pigit.warehouse.infrastructure.ProductJpaRepository;
import com.pigit.warehouse.infrastructure.StockMovementJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

@Service
public class WarehouseApiImpl implements WarehouseApi {

    private final InventoryRepository inventoryRepository;
    private final StockMovementJpaRepository stockMovementRepository;
    private final ProductJpaRepository productJpaRepository;
    private final BusinessClock clock;

    public WarehouseApiImpl(
            InventoryRepository inventoryRepository,
            StockMovementJpaRepository stockMovementRepository,
            ProductJpaRepository productJpaRepository,
            BusinessClock clock
    ) {
        this.inventoryRepository = inventoryRepository;
        this.stockMovementRepository = stockMovementRepository;
        this.productJpaRepository = productJpaRepository;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void issueForSale(Long orderId, Long productId, int qty, Long actorUserId) {
        issueForSaleBatch(orderId, List.of(new SaleIssueLine(productId, qty)), actorUserId);
    }

    @Override
    @Transactional
    public void issueForSaleBatch(Long orderId, List<SaleIssueLine> lines, Long actorUserId) {
        if (lines == null || lines.isEmpty()) {
            return;
        }
        // Aggregate and sort strictly by productId ASC to prevent deadlocks (Architecture 1.10)
        TreeMap<Long, Integer> sortedQtyByProduct = new TreeMap<>();
        for (SaleIssueLine line : lines) {
            if (line.qty() > 0) {
                sortedQtyByProduct.merge(line.productId(), line.qty(), Integer::sum);
            }
        }
        if (sortedQtyByProduct.isEmpty()) {
            return;
        }

        List<Long> sortedProductIds = List.copyOf(sortedQtyByProduct.keySet());
        inventoryRepository.lockInventoryRowsInProductOrder(sortedProductIds, null);

        Instant now = clock.now();
        for (Map.Entry<Long, Integer> entry : sortedQtyByProduct.entrySet()) {
            Long productId = entry.getKey();
            int qty = entry.getValue();
            inventoryRepository.deductAtomic(productId, null, qty);

            List<InventoryRepository.LotAllocation> fifoLots = inventoryRepository.allocateFifo(productId, null, qty);
            for (InventoryRepository.LotAllocation lot : fifoLots) {
                stockMovementRepository.save(StockMovement.forSale(
                        productId,
                        lot.quantity(),
                        lot.importDetailId(),
                        orderId,
                        "Giao hàng thành công tận trại",
                        actorUserId,
                        now
                ));
            }
        }
    }

    @Override
    @Transactional
    public void issueForFeedUsage(Long feedUsageId, Long productId, int bags, Long farmId, Long actorUserId) {
        if (bags <= 0) {
            throw new IllegalArgumentException("Số bao cám xuất phải lớn hơn 0.");
        }
        Long effectiveFarmId = farmId;
        inventoryRepository.lockInventoryRowsInProductOrder(List.of(productId), farmId);

        boolean deducted = inventoryRepository.tryDeductAtomic(productId, farmId, bags);
        if (!deducted && farmId != null) {
            // Fallback to home warehouse AND record movement at farm_id = NULL so ledger & cache never drift
            inventoryRepository.lockInventoryRowsInProductOrder(List.of(productId), null);
            deducted = inventoryRepository.tryDeductAtomic(productId, null, bags);
            if (deducted) {
                effectiveFarmId = null;
            }
        }
        if (!deducted) {
            throw BusinessException.conflict(
                    ErrorCode.INSUFFICIENT_STOCK,
                    "Tồn kho cám không đủ để xuất " + bags + " bao."
            );
        }

        Instant now = clock.now();
        List<InventoryRepository.LotAllocation> fifoLots = inventoryRepository.allocateFifo(productId, effectiveFarmId, bags);
        for (InventoryRepository.LotAllocation lot : fifoLots) {
            stockMovementRepository.save(StockMovement.forFeedIssue(
                    productId,
                    effectiveFarmId,
                    lot.quantity(),
                    lot.importDetailId(),
                    feedUsageId,
                    "Xuất cám cho heo ăn tại chuồng",
                    actorUserId,
                    now
            ));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Long> findImportPrice(Long productId) {
        return productJpaRepository.findById(productId).map(Product::getImportPrice);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProductView> findProduct(Long productId) {
        return productJpaRepository.findById(productId).map(WarehouseApiImpl::toView);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, ProductView> findProductsByIds(Collection<Long> productIds) {
        if (productIds == null || productIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, ProductView> result = new HashMap<>();
        for (Product p : productJpaRepository.findAllById(productIds)) {
            result.put(p.getProductId(), toView(p));
        }
        return result;
    }

    private static ProductView toView(Product p) {
        return new ProductView(
                p.getProductId(),
                p.getProductCode(),
                p.getProductName(),
                p.getUnit(),
                p.getImportPrice(),
                p.getSalePrice()
        );
    }
}
