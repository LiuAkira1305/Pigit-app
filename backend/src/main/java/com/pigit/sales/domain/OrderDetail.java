package com.pigit.sales.domain;

import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import jakarta.persistence.*;

@Entity
@Table(name = "order_details")
public class OrderDetail {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_detail_id")
    private Long orderDetailId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "ordered_qty", nullable = false)
    private int orderedQty;

    @Column(name = "delivered_qty")
    private Integer deliveredQty;

    @Column(name = "unit_price", nullable = false)
    private long unitPrice;

    protected OrderDetail() {
    }

    static OrderDetail create(Order order, Long productId, int orderedQty, long unitPrice) {
        if (productId == null) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Thiếu mã sản phẩm trong đơn hàng.");
        }
        if (orderedQty <= 0) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Số lượng đặt hàng phải lớn hơn 0.");
        }
        if (unitPrice < 0) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Đơn giá sản phẩm không được âm.");
        }
        OrderDetail d = new OrderDetail();
        d.order = order;
        d.productId = productId;
        d.orderedQty = orderedQty;
        d.unitPrice = unitPrice;
        return d;
    }

    void markDeliveredFull() {
        this.deliveredQty = this.orderedQty;
    }

    void setDeliveredQty(int qty) {
        if (qty < 0) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Số lượng thực giao không được âm.");
        }
        this.deliveredQty = qty;
    }

    public long orderedLineAmount() {
        return (long) orderedQty * unitPrice;
    }

    public long deliveredLineAmount() {
        int actual = deliveredQty != null ? deliveredQty : orderedQty;
        return (long) actual * unitPrice;
    }

    public Long getOrderDetailId() {
        return orderDetailId;
    }

    public Long getProductId() {
        return productId;
    }

    public int getOrderedQty() {
        return orderedQty;
    }

    public Integer getDeliveredQty() {
        return deliveredQty;
    }

    public long getUnitPrice() {
        return unitPrice;
    }
}
