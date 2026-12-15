package com.pigit.notification.application;

import com.pigit.farm.PigSick;
import com.pigit.ledger.DraftAwaitingConfirmation;
import com.pigit.ledger.LedgerEntryPosted;
import com.pigit.sales.OrderAwaitingConfirmation;
import com.pigit.shared.events.InventoryDriftDetected;
import com.pigit.shipping.events.DeliveryFailedEvent;
import com.pigit.shipping.events.DeliveryMismatchEvent;
import com.pigit.warehouse.ExpiringLotDetected;
import com.pigit.warehouse.LowStockDetected;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Async, durable (@ApplicationModuleListener) handlers — run after the publishing
 * transaction commits; failures are retried via event_publication.
 */
@Component
public class DomainEventListeners {

    private final NotificationDispatchService dispatch;

    public DomainEventListeners(NotificationDispatchService dispatch) {
        this.dispatch = dispatch;
    }

    @ApplicationModuleListener
    void onLedgerEntryPosted(LedgerEntryPosted event) {
        dispatch.notifyAdmins(
                "LEDGER_POSTED",
                "Sổ chính: ghi " + event.sourceType() + " " + event.amount() + "đ (#SC-" + event.ledgerId() + ")",
                "LEDGER",
                event.ledgerId()
        );
    }

    @ApplicationModuleListener
    void onDraftAwaitingConfirmation(DraftAwaitingConfirmation event) {
        dispatch.notifyAdmins(
                "ORDER_AWAITING_CONFIRM",
                "Có phiếu nháp mới #DN-" + event.draftId() + " chờ duyệt",
                "DRAFT",
                event.draftId()
        );
    }

    @ApplicationModuleListener
    void onDeliveryMismatch(DeliveryMismatchEvent event) {
        dispatch.notifyAdmins(
                "DELIVERY_MISMATCH",
                "Đơn #ORD-" + event.orderId() + " giao lệch số lượng cần chủ đại lý xác nhận",
                "ORDER",
                event.orderId()
        );
    }

    @ApplicationModuleListener
    void onDeliveryFailed(DeliveryFailedEvent event) {
        dispatch.notifyAdmins(
                "DELIVERY_FAILED",
                "Đơn #ORD-" + event.orderId() + " giao thất bại: " + event.failReason(),
                "ORDER",
                event.orderId()
        );
    }

    @ApplicationModuleListener
    void onOrderAwaitingConfirmation(OrderAwaitingConfirmation event) {
        dispatch.notifyAdmins(
                "ORDER_AWAITING_CONFIRMATION",
                "Đơn App #ORD-" + event.orderId() + " chờ duyệt (" + event.paymentStatus() + ", "
                        + event.totalAmount() + "đ)",
                "ORDER",
                event.orderId()
        );
    }

    @ApplicationModuleListener
    void onPigSick(PigSick event) {
        dispatch.notifyAdmins(
                "PIG_SICK",
                event.penName() + " báo " + event.sickQty() + " con heo cần kiểm tra thú y",
                "PIG_HEALTH",
                event.healthId()
        );
    }

    @ApplicationModuleListener
    void onLowStock(LowStockDetected event) {
        dispatch.notifyAdminsOncePerDay(
                "LOW_STOCK",
                "Cảnh báo tồn thấp: " + event.productCode() + " " + event.productName()
                        + " còn " + event.homeStock() + " (ngưỡng " + event.minStockAlert() + ")",
                "PRODUCT",
                event.productId()
        );
    }

    @ApplicationModuleListener
    void onExpiringLot(ExpiringLotDetected event) {
        dispatch.notifyAdminsOncePerDay(
                "EXPIRING_LOT",
                "Lô sắp hết hạn: " + event.productCode() + " còn " + event.qtyRemaining()
                        + " bao, HSD " + event.expiryDate() + " (còn " + event.daysLeft() + " ngày)",
                "LOT",
                event.detailId()
        );
    }

    @ApplicationModuleListener
    void onInventoryDrift(InventoryDriftDetected event) {
        dispatch.notifyAdminsOncePerDay(
                "INVENTORY_DRIFT",
                event.message(),
                event.checkType(),
                (long) event.driftCount()
        );
    }
}
