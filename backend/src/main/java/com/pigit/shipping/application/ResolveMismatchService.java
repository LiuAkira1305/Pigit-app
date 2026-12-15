package com.pigit.shipping.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.LedgerApi;
import com.pigit.sales.OrderSnapshot;
import com.pigit.sales.SalesApi;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shipping.web.dto.ShippingDtos.ResolveMismatchResponse;
import com.pigit.warehouse.WarehouseApi;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class ResolveMismatchService {

    private final JdbcTemplate jdbc;
    private final LedgerApi ledgerApi;
    private final SalesApi salesApi;
    private final WarehouseApi warehouseApi;
    private final IdentityApi identityApi;

    public ResolveMismatchService(
            JdbcTemplate jdbc,
            LedgerApi ledgerApi,
            SalesApi salesApi,
            WarehouseApi warehouseApi,
            IdentityApi identityApi
    ) {
        this.jdbc = jdbc;
        this.ledgerApi = ledgerApi;
        this.salesApi = salesApi;
        this.warehouseApi = warehouseApi;
        this.identityApi = identityApi;
    }

    @Transactional
    public ResolveMismatchResponse resolve(Long adminId, long stopId, String ip) {
        List<Map<String, Object>> rows = jdbc.queryForList("""
                SELECT ts.stop_id, ts.trip_id, ts.order_id, ts.stop_status, t.trip_status
                FROM trip_stops ts
                JOIN trips t ON t.trip_id = ts.trip_id
                WHERE ts.stop_id = ?
                FOR UPDATE
                """, stopId);
        if (rows.isEmpty()) {
            throw BusinessException.notFound("Không tìm thấy điểm giao #" + stopId);
        }

        Map<String, Object> stop = rows.get(0);
        String tripStatus = String.valueOf(stop.get("trip_status"));
        String stopStatus = String.valueOf(stop.get("stop_status"));
        Long orderId = ((Number) stop.get("order_id")).longValue();

        if (!"ACTIVE".equals(tripStatus)) {
            throw BusinessException.conflict(ErrorCode.TRIP_LOCKED, "Chuyến xe đã khóa (COMPLETED_LOCKED), không thể chốt lệch.");
        }
        if (!"MISMATCH_QTY".equals(stopStatus)) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Chỉ có thể chốt lệch cho điểm giao đang ở trạng thái MISMATCH_QTY.");
        }

        // 1. Finalize order MISMATCH_QTY -> DELIVERED & recalculate actual totalAmount
        OrderSnapshot order = salesApi.finalizeMismatchDelivery(orderId);

        // 2. Deduct warehouse stock according to exact per-line deliveredQty (product_id ASC + FIFO)
        List<WarehouseApi.SaleIssueLine> deliveredLines = new ArrayList<>();
        int totalDeliveredBags = 0;
        for (OrderSnapshot.OrderLine line : order.lines()) {
            int deliveredQty = line.deliveredQty() != null ? line.deliveredQty() : line.orderedQty();
            totalDeliveredBags += deliveredQty;
            if (deliveredQty > 0) {
                deliveredLines.add(new WarehouseApi.SaleIssueLine(line.productId(), deliveredQty));
            }
        }
        if (!deliveredLines.isEmpty()) {
            warehouseApi.issueForSaleBatch(orderId, deliveredLines, adminId);
        }

        // 3. Post DELIVERY_MISMATCH_MANUAL to main_ledgers ONLY if paymentStatus == DEBT and actualAmount > 0
        Long ledgerId = null;
        if ("DEBT".equals(order.paymentStatus()) && order.totalAmount() > 0) {
            if (ledgerApi.hasLedgerForOrder(orderId)) {
                throw BusinessException.conflict(ErrorCode.CONFLICT, "Đơn hàng này đã được chốt vào Sổ chính trước đó.");
            }
            ledgerId = ledgerApi.postManualDeliveryMismatch(
                    order.customerId(),
                    orderId,
                    order.totalAmount(),
                    "Chốt giao lệch · Thực nhận " + totalDeliveredBags + " bao (#ORD-" + orderId + ")",
                    adminId
            );
        }

        // 4. Update stop -> DELIVERED in the same transaction
        jdbc.update("UPDATE trip_stops SET stop_status = 'DELIVERED' WHERE stop_id = ?", stopId);

        identityApi.audit(adminId, "RESOLVE_MISMATCH", "trip_stops", stopId, ip);
        if (ledgerId != null) {
            return new ResolveMismatchResponse(
                    orderId,
                    ledgerId,
                    order.totalAmount(),
                    "Đã trừ kho theo số lượng thực giao và chốt vào Sổ chính (#SC-" + ledgerId + ")!"
            );
        }
        return new ResolveMismatchResponse(
                orderId,
                null,
                order.totalAmount(),
                "Đã chốt đơn lệch và trừ kho theo số lượng thực giao (không phát sinh công nợ)!"
        );
    }
}
