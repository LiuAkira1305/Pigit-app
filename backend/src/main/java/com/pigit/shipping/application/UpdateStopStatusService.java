package com.pigit.shipping.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.LedgerApi;
import com.pigit.sales.OrderSnapshot;
import com.pigit.sales.SalesApi;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shipping.events.DeliveryCompletedEvent;
import com.pigit.shipping.events.DeliveryFailedEvent;
import com.pigit.shipping.events.DeliveryMismatchEvent;
import com.pigit.shipping.web.dto.ShippingDtos.StopDeliveredResponse;
import com.pigit.shipping.web.dto.ShippingDtos.StopMismatchItemRequest;
import com.pigit.shipping.web.dto.ShippingDtos.UpdateStopStatusRequest;
import com.pigit.warehouse.WarehouseApi;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shipping orchestrator for delivery stop outcomes (Hình 2 & Hình 3).
 * Locks trip_stops row (FOR UPDATE), validates trip_status == ACTIVE & stop_status == PENDING,
 * then coordinates sales -> warehouse -> ledger (DEBT only) -> domain events.
 * Notifications are handled asynchronously by notification module listeners.
 */
@Service
public class UpdateStopStatusService {

    private final JdbcTemplate jdbc;
    private final SalesApi salesApi;
    private final WarehouseApi warehouseApi;
    private final LedgerApi ledgerApi;
    private final IdentityApi identityApi;
    private final ApplicationEventPublisher eventPublisher;

    public UpdateStopStatusService(
            JdbcTemplate jdbc,
            SalesApi salesApi,
            WarehouseApi warehouseApi,
            LedgerApi ledgerApi,
            IdentityApi identityApi,
            ApplicationEventPublisher eventPublisher
    ) {
        this.jdbc = jdbc;
        this.salesApi = salesApi;
        this.warehouseApi = warehouseApi;
        this.ledgerApi = ledgerApi;
        this.identityApi = identityApi;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public StopDeliveredResponse update(
            Long actorUserId,
            String actorRole,
            long stopId,
            UpdateStopStatusRequest body,
            String ip
    ) {
        String status = body.status() != null ? body.status().trim().toUpperCase() : "";

        // Lock trip_stops row & read trip status atomically
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT ts.stop_id, ts.trip_id, ts.order_id, ts.stop_status, t.shipper_id, t.trip_status
                FROM trip_stops ts
                JOIN trips t ON t.trip_id = ts.trip_id
                WHERE ts.stop_id = ?
                FOR UPDATE
                """, stopId);
        if (rows.isEmpty()) {
            throw BusinessException.notFound("Không tìm thấy điểm giao #" + stopId);
        }

        Map<String, Object> stop = rows.get(0);
        Long tripId = ((Number) stop.get("trip_id")).longValue();
        Long orderId = ((Number) stop.get("order_id")).longValue();
        Long shipperId = ((Number) stop.get("shipper_id")).longValue();
        String tripStatus = String.valueOf(stop.get("trip_status"));
        String currentStopStatus = String.valueOf(stop.get("stop_status"));

        if (!"ACTIVE".equals(tripStatus)) {
            throw BusinessException.conflict(ErrorCode.TRIP_LOCKED, "Chuyến xe đã khóa (COMPLETED_LOCKED), không thể cập nhật điểm giao.");
        }
        if (!"PENDING".equals(currentStopStatus)) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Điểm giao #" + stopId + " đã được xử lý (" + currentStopStatus + "), không thể cập nhật lại.");
        }
        if ("SHIPPER".equals(actorRole) && !actorUserId.equals(shipperId)) {
            throw BusinessException.forbidden("Bạn chỉ có thể cập nhật điểm giao thuộc chuyến xe của mình.");
        }

        if ("DELIVERED".equals(status)) {
            jdbc.update("UPDATE trip_stops SET stop_status = 'DELIVERED', delivered_at = UTC_TIMESTAMP() WHERE stop_id = ?", stopId);

            // 1. Transition Order -> DELIVERED & set delivered_qty = ordered_qty
            OrderSnapshot order = salesApi.recordDelivered(orderId);

            // 2. Deduct warehouse stock in product_id ASC order (FIFO lots)
            List<WarehouseApi.SaleIssueLine> issueLines = order.lines().stream()
                    .map(l -> new WarehouseApi.SaleIssueLine(l.productId(), l.orderedQty()))
                    .toList();
            if (!issueLines.isEmpty()) {
                warehouseApi.issueForSaleBatch(orderId, issueLines, actorUserId);
            }

            // 3. ONLY post debt to main_ledgers if order.paymentStatus == DEBT
            long actualTotal = order.lines().stream()
                    .mapToLong(l -> (long) l.orderedQty() * l.unitPrice())
                    .sum();
            long debtAmount = actualTotal > 0 ? actualTotal : order.totalAmount();
            if ("DEBT".equals(order.paymentStatus()) && !ledgerApi.hasLedgerForOrder(orderId)) {
                ledgerApi.postDeliveryDebt(
                        order.customerId(),
                        orderId,
                        debtAmount,
                        "Giao hàng tận trại · Đơn #ORD-" + orderId
                );
            }

            // 4. Publish domain event & audit
            eventPublisher.publishEvent(new DeliveryCompletedEvent(
                    tripId, stopId, orderId, order.customerId(), order.paymentStatus(), debtAmount, actorUserId
            ));
            identityApi.audit(actorUserId, "STOP_DELIVERED", "trip_stops", stopId, ip);
            String message = "DEBT".equals(order.paymentStatus())
                    ? "Đã xác nhận giao đủ hàng, trừ kho FIFO và ghi công nợ vào Sổ chính!"
                    : "Đã xác nhận giao đủ hàng và trừ kho FIFO (đơn đã thanh toán, không ghi nợ)!";
            return new StopDeliveredResponse(orderId, order.paymentStatus(), message);
        }

        if ("MISMATCH_QTY".equals(status)) {
            String note = body.note() != null && !body.note().isBlank()
                    ? body.note().trim()
                    : "Giao chênh lệch số lượng";
            OrderSnapshot currentOrder = salesApi.getOrder(orderId);
            Map<Long, Integer> deliveredByProductId = new HashMap<>();

            if (body.items() != null && !body.items().isEmpty()) {
                for (StopMismatchItemRequest item : body.items()) {
                    deliveredByProductId.put(item.productId(), item.deliveredQty());
                }
            } else if (body.deliveredQty() != null && currentOrder.lines().size() == 1) {
                deliveredByProductId.put(currentOrder.lines().get(0).productId(), body.deliveredQty());
            } else {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR,
                        "Cần truyền danh sách items [{productId, deliveredQty}] khi báo lệch số lượng.");
            }

            jdbc.update("UPDATE trip_stops SET stop_status = 'MISMATCH_QTY', delivered_at = UTC_TIMESTAMP() WHERE stop_id = ?", stopId);
            OrderSnapshot updatedOrder = salesApi.markMismatch(orderId, deliveredByProductId, note);

            eventPublisher.publishEvent(new DeliveryMismatchEvent(
                    tripId, stopId, orderId, updatedOrder.customerId(), note, actorUserId
            ));
            identityApi.audit(actorUserId, "STOP_MISMATCH", "trip_stops", stopId, ip);
            return new StopDeliveredResponse(
                    orderId,
                    null,
                    "Đã báo lệch số lượng từng mặt hàng chờ chủ đại lý chốt sổ!"
            );
        }

        if ("FAILED".equals(status)) {
            String failReason = body.failReason() != null ? body.failReason().trim() : "";
            if (failReason.isEmpty()) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Bắt buộc nhập lý do giao thất bại (failReason).");
            }

            jdbc.update("UPDATE trip_stops SET stop_status = 'FAILED', fail_reason = ? WHERE stop_id = ?", failReason, stopId);
            OrderSnapshot order = salesApi.getOrder(orderId);
            salesApi.markFailed(orderId);

            eventPublisher.publishEvent(new DeliveryFailedEvent(
                    tripId, stopId, orderId, order.customerId(), failReason, actorUserId
            ));
            identityApi.audit(actorUserId, "STOP_FAILED", "trip_stops", stopId, ip);
            return new StopDeliveredResponse(
                    orderId,
                    null,
                    "Đã ghi nhận giao thất bại cho đơn #ORD-" + orderId + "."
            );
        }

        throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Trạng thái điểm giao không hợp lệ: " + status);
    }
}
