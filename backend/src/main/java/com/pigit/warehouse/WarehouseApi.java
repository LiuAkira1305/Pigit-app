package com.pigit.warehouse;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface WarehouseApi {

    record SaleIssueLine(Long productId, int qty) {
    }

    record ProductView(
            Long productId,
            String productCode,
            String productName,
            String unit,
            long importPrice,
            long salePrice
    ) {
    }

    void issueForSale(Long orderId, Long productId, int qty, Long actorUserId);

    void issueForSaleBatch(Long orderId, List<SaleIssueLine> lines, Long actorUserId);

    void issueForFeedUsage(Long feedUsageId, Long productId, int bags, Long farmId, Long actorUserId);

    Optional<Long> findImportPrice(Long productId);

    Optional<ProductView> findProduct(Long productId);

    Map<Long, ProductView> findProductsByIds(Collection<Long> productIds);
}
