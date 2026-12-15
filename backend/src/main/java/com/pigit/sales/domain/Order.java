package com.pigit.sales.domain;

import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "orders")
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_source", nullable = false, length = 10)
    private OrderSource orderSource;

    @Enumerated(EnumType.STRING)
    @Column(name = "order_status", nullable = false, length = 30)
    private OrderStatus orderStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false, length = 10)
    private PaymentStatus paymentStatus;

    @Column(name = "order_date", nullable = false)
    private LocalDate orderDate;

    @Column(name = "expected_receive_date")
    private LocalDate expectedReceiveDate;

    @Column(name = "total_amount", nullable = false)
    private long totalAmount;

    @Column(name = "note", length = 500)
    private String note;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "confirmed_by")
    private Long confirmedBy;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<OrderDetail> details = new ArrayList<>();

    protected Order() {
    }

    public record LineSpec(Long productId, int orderedQty, long unitPrice) {
    }

    public static Order createAppOrder(
            Long customerId,
            PaymentStatus paymentStatus,
            LocalDate orderDate,
            LocalDate expectedReceiveDate,
            String note,
            Long createdBy,
            List<LineSpec> lines,
            Instant now
    ) {
        Order order = baseCreate(customerId, OrderSource.APP, OrderStatus.AWAITING_CONFIRMATION,
                paymentStatus, orderDate, expectedReceiveDate, note, createdBy, lines, now);
        return order;
    }

    public static Order createPhoneOrder(
            Long customerId,
            PaymentStatus paymentStatus,
            LocalDate orderDate,
            LocalDate expectedReceiveDate,
            String note,
            Long createdBy,
            List<LineSpec> lines,
            Instant now
    ) {
        Order order = baseCreate(customerId, OrderSource.PHONE, OrderStatus.PENDING,
                paymentStatus, orderDate, expectedReceiveDate, note, createdBy, lines, now);
        order.confirmedBy = createdBy;
        order.confirmedAt = now;
        return order;
    }

    /**
     * Bán tại quầy: khách lấy hàng ngay (tự vận chuyển). Order vào DELIVERED ngay,
     * không qua trip. Dùng OrderSource.PHONE + note prefix để tránh đổi enum DB.
     */
    public static Order createCounterSale(
            Long customerId,
            PaymentStatus paymentStatus,
            LocalDate orderDate,
            String note,
            Long createdBy,
            List<LineSpec> lines,
            Instant now
    ) {
        String prefixed = note == null || note.isBlank()
                ? "Bán tại quầy"
                : (note.trim().startsWith("Bán tại quầy") ? note.trim() : "Bán tại quầy · " + note.trim());
        Order order = baseCreate(
                customerId,
                OrderSource.PHONE,
                OrderStatus.DELIVERED,
                paymentStatus,
                orderDate,
                orderDate,
                prefixed,
                createdBy,
                lines,
                now
        );
        order.confirmedBy = createdBy;
        order.confirmedAt = now;
        for (OrderDetail detail : order.details) {
            detail.markDeliveredFull();
        }
        return order;
    }

    private static Order baseCreate(
            Long customerId,
            OrderSource source,
            OrderStatus status,
            PaymentStatus paymentStatus,
            LocalDate orderDate,
            LocalDate expectedReceiveDate,
            String note,
            Long createdBy,
            List<LineSpec> lines,
            Instant now
    ) {
        if (customerId == null) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Thiếu thông tin khách hàng.");
        }
        if (lines == null || lines.isEmpty()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Đơn hàng phải có ít nhất 1 mặt hàng.");
        }
        Order order = new Order();
        order.customerId = customerId;
        order.orderSource = source;
        order.orderStatus = status;
        order.paymentStatus = paymentStatus != null ? paymentStatus : PaymentStatus.DEBT;
        order.orderDate = orderDate;
        order.expectedReceiveDate = expectedReceiveDate;
        order.note = normalize(note);
        order.createdBy = createdBy;
        order.createdAt = now;
        order.updatedAt = now;

        long total = 0;
        for (LineSpec spec : lines) {
            OrderDetail detail = OrderDetail.create(order, spec.productId(), spec.orderedQty(), spec.unitPrice());
            order.details.add(detail);
            total += detail.orderedLineAmount();
        }
        order.totalAmount = total;
        return order;
    }

    /**
     * Hình 5: AWAITING_CONFIRMATION -> PENDING (Admin/Senior Staff confirms App order).
     */
    public void confirm(Long adminUserId, Instant now) {
        if (this.orderStatus != OrderStatus.AWAITING_CONFIRMATION) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Chỉ có thể duyệt đơn hàng đang ở trạng thái chờ xác nhận (AWAITING_CONFIRMATION).");
        }
        this.orderStatus = OrderStatus.PENDING;
        this.confirmedBy = adminUserId;
        this.confirmedAt = now;
        this.updatedAt = now;
    }

    /**
     * Hình 5: AWAITING_CONFIRMATION | PENDING -> CANCELLED.
     */
    public void cancel(String reason, Instant now) {
        if (this.orderStatus != OrderStatus.AWAITING_CONFIRMATION && this.orderStatus != OrderStatus.PENDING) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Chỉ có thể hủy đơn ở trạng thái chờ xác nhận hoặc chờ giao.");
        }
        this.orderStatus = OrderStatus.CANCELLED;
        if (reason != null && !reason.trim().isEmpty()) {
            this.note = reason.trim();
        }
        this.updatedAt = now;
    }

    /**
     * Hình 5: PENDING -> DELIVERING (assigned to a delivery trip).
     */
    public void markDelivering(Instant now) {
        if (this.orderStatus != OrderStatus.PENDING) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Đơn hàng #ORD-" + orderId + " không ở trạng thái PENDING để xếp chuyến.");
        }
        this.orderStatus = OrderStatus.DELIVERING;
        this.updatedAt = now;
    }

    /**
     * Hình 5: DELIVERING -> DELIVERED (shipper delivered full ordered quantities).
     */
    public void markDeliveredFull(Instant now) {
        if (this.orderStatus != OrderStatus.DELIVERING) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Đơn hàng #ORD-" + orderId + " không ở trạng thái đang giao (DELIVERING).");
        }
        for (OrderDetail detail : this.details) {
            detail.markDeliveredFull();
        }
        this.orderStatus = OrderStatus.DELIVERED;
        this.updatedAt = now;
    }

    /**
     * Hình 5: DELIVERING -> MISMATCH_QTY (shipper reports per-line delivered quantities).
     */
    public void markMismatch(Map<Long, Integer> deliveredByProductId, String mismatchNote, Instant now) {
        if (this.orderStatus != OrderStatus.DELIVERING) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Đơn hàng #ORD-" + orderId + " không ở trạng thái đang giao (DELIVERING).");
        }
        if (deliveredByProductId == null || deliveredByProductId.isEmpty()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                    "Cần cung cấp số lượng thực giao theo từng sản phẩm khi báo lệch.");
        }
        for (OrderDetail detail : this.details) {
            Integer actualQty = deliveredByProductId.get(detail.getProductId());
            if (actualQty == null) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                        "Thiếu số lượng thực giao cho sản phẩm #" + detail.getProductId() + ".");
            }
            detail.setDeliveredQty(actualQty);
        }
        this.orderStatus = OrderStatus.MISMATCH_QTY;
        if (mismatchNote != null && !mismatchNote.trim().isEmpty()) {
            this.note = mismatchNote.trim();
        }
        this.updatedAt = now;
    }

    /**
     * Hình 5: MISMATCH_QTY -> DELIVERED (Admin resolves mismatch & updates totalAmount to actual delivered).
     */
    public void finalizeMismatchDelivery(Instant now) {
        if (this.orderStatus != OrderStatus.MISMATCH_QTY) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Chỉ có thể chốt lệch cho đơn đang ở trạng thái MISMATCH_QTY.");
        }
        long actualTotal = 0;
        for (OrderDetail detail : this.details) {
            actualTotal += detail.deliveredLineAmount();
        }
        this.totalAmount = actualTotal;
        this.orderStatus = OrderStatus.DELIVERED;
        this.updatedAt = now;
    }

    /**
     * Hình 5: DELIVERING -> FAILED.
     */
    public void markFailed(Instant now) {
        if (this.orderStatus != OrderStatus.DELIVERING) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Đơn hàng #ORD-" + orderId + " không ở trạng thái đang giao (DELIVERING).");
        }
        this.orderStatus = OrderStatus.FAILED;
        this.updatedAt = now;
    }

    /**
     * Hình 5: FAILED -> PENDING (Admin reopens failed order for redelivery).
     */
    public void reopenForRedelivery(Instant now) {
        if (this.orderStatus != OrderStatus.FAILED) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Chỉ có thể mở giao lại đơn hàng ở trạng thái FAILED.");
        }
        this.orderStatus = OrderStatus.PENDING;
        this.updatedAt = now;
    }

    private static String normalize(String v) {
        if (v == null || v.trim().isEmpty()) {
            return null;
        }
        return v.trim();
    }

    public Long getOrderId() {
        return orderId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public OrderSource getOrderSource() {
        return orderSource;
    }

    public OrderStatus getOrderStatus() {
        return orderStatus;
    }

    public PaymentStatus getPaymentStatus() {
        return paymentStatus;
    }

    public LocalDate getOrderDate() {
        return orderDate;
    }

    public LocalDate getExpectedReceiveDate() {
        return expectedReceiveDate;
    }

    public long getTotalAmount() {
        return totalAmount;
    }

    public String getNote() {
        return note;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public Long getConfirmedBy() {
        return confirmedBy;
    }

    public Instant getConfirmedAt() {
        return confirmedAt;
    }

    public List<OrderDetail> getDetails() {
        return Collections.unmodifiableList(details);
    }
}
