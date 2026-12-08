package com.pigit.sales.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "order_details")
public class OrderDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_detail_id")
    private Long orderDetailId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "ordered_qty", nullable = false)
    private Integer orderedQty;

    @Column(name = "delivered_qty")
    private Integer deliveredQty;

    @Column(name = "unit_price", nullable = false)
    private Long unitPrice;

    protected OrderDetail() {
    }

    public OrderDetail(Long orderId, Long productId, Integer orderedQty, Long unitPrice) {
        this.orderId = orderId;
        this.productId = productId;
        this.orderedQty = orderedQty;
        this.unitPrice = unitPrice;
    }

    public Long getOrderDetailId() {
        return orderDetailId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getProductId() {
        return productId;
    }

    public Integer getOrderedQty() {
        return orderedQty;
    }

    public Integer getDeliveredQty() {
        return deliveredQty;
    }

    public Long getUnitPrice() {
        return unitPrice;
    }
}
