package com.pigit.sales.application;

import com.pigit.ledger.LedgerApi;
import com.pigit.notification.NotificationApi;
import com.pigit.sales.OrderSnapshot;
import com.pigit.sales.SalesApi;
import com.pigit.sales.infrastructure.OrderRepository;
import com.pigit.warehouse.WarehouseApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class SalesApiImpl implements SalesApi {

    private final OrderRepository orderRepository;
    private final WarehouseApi warehouseApi;
    private final LedgerApi ledgerApi;
    private final NotificationApi notificationApi;
    private final CreateOrderHandler createOrderHandler;

    public SalesApiImpl(
            OrderRepository orderRepository,
            WarehouseApi warehouseApi,
            LedgerApi ledgerApi,
            NotificationApi notificationApi,
            CreateOrderHandler createOrderHandler
    ) {
        this.orderRepository = orderRepository;
        this.warehouseApi = warehouseApi;
        this.ledgerApi = ledgerApi;
        this.notificationApi = notificationApi;
        this.createOrderHandler = createOrderHandler;
    }

    @Override
    @Transactional
    public Long createPhoneOrder(Long actorUserId, Map<String, Object> body, String ip) {
        return createOrderHandler.handle(actorUserId, body, ip);
    }

    @Override
    @Transactional
    public void recordDelivered(Long orderId, Long actorUserId) {
        OrderSnapshot order = orderRepository.findSnapshot(orderId);
        orderRepository.setDeliveredQtyFromOrdered(orderId);
        orderRepository.updateStatus(orderId, "DELIVERED");

        long actualTotal = 0;
        for (OrderSnapshot.OrderLine line : order.lines()) {
            int qty = line.orderedQty();
            actualTotal += qty * line.unitPrice();
            warehouseApi.issueForSale(orderId, line.productId(), qty, actorUserId);
        }

        if (!ledgerApi.hasLedgerForOrder(orderId)) {
            long debtAmount = actualTotal > 0 ? actualTotal : order.totalAmount();
            ledgerApi.postDeliveryDebt(
                    order.customerId(),
                    orderId,
                    debtAmount,
                    "Giao hàng tận trại · Đơn #ORD-" + orderId
            );
        }
    }

    @Override
    public void markDelivering(Long orderId) {
        orderRepository.updateStatus(orderId, "DELIVERING");
    }

    @Override
    public void markMismatch(Long orderId, int deliveredQty, String note) {
        orderRepository.setDeliveredQty(orderId, deliveredQty);
        orderRepository.updateStatusWithNote(orderId, "MISMATCH_QTY", note);
        notificationApi.notifyAdmins(
                "DELIVERY_MISMATCH",
                "Đơn #ORD-" + orderId + " giao lệch số bao cần chủ đại lý xác nhận",
                "ORDER",
                orderId
        );
    }

    @Override
    public void markFailed(Long orderId) {
        orderRepository.updateStatus(orderId, "FAILED");
    }

    @Override
    public void finalizeMismatchDelivery(Long orderId) {
        orderRepository.updateStatus(orderId, "DELIVERED");
    }

    @Override
    public OrderSnapshot getOrder(Long orderId) {
        return orderRepository.findSnapshot(orderId);
    }
}