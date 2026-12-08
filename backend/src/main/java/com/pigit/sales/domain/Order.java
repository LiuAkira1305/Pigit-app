package com.pigit.sales.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "order_source", nullable = false, length = 20)
    private String orderSource;

    @Column(name = "order_status", nullable = false, length = 30)
    private String orderStatus;

    @Column(name = "payment_status", nullable = false, length = 20)
    private String paymentStatus = "DEBT";

    @Column(name = "order_date", nullable = false)
    private LocalDate orderDate;

    @Column(name = "expected_receive_date")
    private LocalDate expectedReceiveDate;

    @Column(name = "total_amount", nullable = false)
    private Long totalAmount = 0L;

    @Column(name = "note", length = 500)
    private String note;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "confirmed_by")
    private Long confirmedBy;

    @Column(name = "confirmed_at")
    private LocalDateTime confirmedAt;

    protected Order() {
    }

    public Order(
            Long customerId,
            String orderSource,
            String orderStatus,
            String paymentStatus,
            LocalDate orderDate,
            Long totalAmount,
            String note,
            Long createdBy,
            Long confirmedBy,
            LocalDateTime confirmedAt
    ) {
        this.customerId = customerId;
        this.orderSource = orderSource;
        this.orderStatus = orderStatus;
        this.paymentStatus = paymentStatus;
        this.orderDate = orderDate;
        this.totalAmount = totalAmount;
        this.note = note;
        this.createdBy = createdBy;
        this.confirmedBy = confirmedBy;
        this.confirmedAt = confirmedAt;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public String getOrderSource() {
        return orderSource;
    }

    public String getOrderStatus() {
        return orderStatus;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public Long getTotalAmount() {
        return totalAmount;
    }

    public String getNote() {
        return note;
    }
}
