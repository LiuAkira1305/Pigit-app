package com.pigit.warehouse.domain;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Append-only stock ledger entry (source of truth for inventory balances and lot balances).
 */
@Entity
@Table(name = "stock_movements")
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "movement_id")
    private Long movementId;

    @Column(name = "product_id", nullable = false, updatable = false)
    private Long productId;

    @Column(name = "farm_id", updatable = false)
    private Long farmId;

    @Column(name = "qty_change", nullable = false, updatable = false)
    private int qtyChange;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason", nullable = false, updatable = false, length = 20)
    private StockMovementReason reason;

    @Column(name = "import_detail_id", updatable = false)
    private Long importDetailId;

    @Column(name = "order_id", updatable = false)
    private Long orderId;

    @Column(name = "feed_usage_id", updatable = false)
    private Long feedUsageId;

    @Column(name = "note", updatable = false, length = 255)
    private String note;

    @Column(name = "created_by", updatable = false)
    private Long createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected StockMovement() {
    }

    public static StockMovement forImport(
            Long productId, Long farmId, int qty, Long importDetailId, String note, Long createdBy, Instant now
    ) {
        if (qty <= 0 || importDetailId == null) {
            throw new IllegalArgumentException("IMPORT movement requires qty > 0 and importDetailId");
        }
        return build(productId, farmId, qty, StockMovementReason.IMPORT, importDetailId, null, null, note, createdBy, now);
    }

    public static StockMovement forSale(
            Long productId, int qty, Long importDetailId, Long orderId, String note, Long createdBy, Instant now
    ) {
        if (qty <= 0 || orderId == null) {
            throw new IllegalArgumentException("SALE movement requires qty > 0 and orderId");
        }
        return build(productId, null, -qty, StockMovementReason.SALE, importDetailId, orderId, null, note, createdBy, now);
    }

    public static StockMovement forFeedIssue(
            Long productId, Long farmId, int qty, Long importDetailId, Long feedUsageId, String note, Long createdBy, Instant now
    ) {
        if (qty <= 0 || feedUsageId == null) {
            throw new IllegalArgumentException("FEED_ISSUE movement requires qty > 0 and feedUsageId");
        }
        return build(productId, farmId, -qty, StockMovementReason.FEED_ISSUE, importDetailId, null, feedUsageId, note, createdBy, now);
    }

    public static StockMovement forTransferOut(
            Long productId, Long fromFarmId, int qty, Long importDetailId, String note, Long createdBy, Instant now
    ) {
        if (qty <= 0) {
            throw new IllegalArgumentException("TRANSFER_OUT movement requires qty > 0");
        }
        return build(productId, fromFarmId, -qty, StockMovementReason.TRANSFER_OUT, importDetailId, null, null, note, createdBy, now);
    }

    public static StockMovement forTransferIn(
            Long productId, Long toFarmId, int qty, Long importDetailId, String note, Long createdBy, Instant now
    ) {
        if (qty <= 0) {
            throw new IllegalArgumentException("TRANSFER_IN movement requires qty > 0");
        }
        return build(productId, toFarmId, qty, StockMovementReason.TRANSFER_IN, importDetailId, null, null, note, createdBy, now);
    }

    public static StockMovement forAdjustment(
            Long productId, Long farmId, int qtyDelta, Long importDetailId, String note, Long createdBy, Instant now
    ) {
        if (qtyDelta == 0) {
            throw new IllegalArgumentException("Số lượng điều chỉnh tồn kho phải khác 0.");
        }
        return build(productId, farmId, qtyDelta, StockMovementReason.ADJUSTMENT, importDetailId, null, null, note, createdBy, now);
    }

    private static StockMovement build(
            Long productId,
            Long farmId,
            int qtyChange,
            StockMovementReason reason,
            Long importDetailId,
            Long orderId,
            Long feedUsageId,
            String note,
            Long createdBy,
            Instant now
    ) {
        StockMovement m = new StockMovement();
        m.productId = productId;
        m.farmId = farmId;
        m.qtyChange = qtyChange;
        m.reason = reason;
        m.importDetailId = importDetailId;
        m.orderId = orderId;
        m.feedUsageId = feedUsageId;
        m.note = note;
        m.createdBy = createdBy;
        m.createdAt = now;
        return m;
    }

    public Long getMovementId() {
        return movementId;
    }

    public Long getProductId() {
        return productId;
    }

    public Long getFarmId() {
        return farmId;
    }

    public int getQtyChange() {
        return qtyChange;
    }

    public StockMovementReason getReason() {
        return reason;
    }

    public Long getImportDetailId() {
        return importDetailId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getFeedUsageId() {
        return feedUsageId;
    }

    public String getNote() {
        return note;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
