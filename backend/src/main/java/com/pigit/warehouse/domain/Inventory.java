package com.pigit.warehouse.domain;

import jakarta.persistence.*;

import java.time.Instant;

/**
 * Cached current inventory balance per (product_id, location_key) protected by @Version optimistic locking.
 */
@Entity
@Table(name = "inventories")
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "inventory_id")
    private Long inventoryId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "farm_id")
    private Long farmId;

    @Column(name = "location_key", insertable = false, updatable = false)
    private Long locationKey;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Version
    @Column(name = "version", nullable = false)
    private long version;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Inventory() {
    }

    public Long getInventoryId() {
        return inventoryId;
    }

    public Long getProductId() {
        return productId;
    }

    public Long getFarmId() {
        return farmId;
    }

    public Long getLocationKey() {
        return locationKey;
    }

    public int getQuantity() {
        return quantity;
    }

    public long getVersion() {
        return version;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
