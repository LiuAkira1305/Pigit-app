package com.farm.management.controller;

import com.farm.management.security.UserPrincipal;
import com.farm.management.service.AuditService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/logistics")
public class LogisticsController {

    private final JdbcTemplate jdbc;
    private final AuditService auditService;

    public LogisticsController(JdbcTemplate jdbc, AuditService auditService) {
        this.jdbc = jdbc;
        this.auditService = auditService;
    }

    @GetMapping("/overview")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','SHIPPER')")
    public Map<String, Object> overview(@AuthenticationPrincipal UserPrincipal principal) {
        boolean isShipper = "SHIPPER".equals(principal.roleCode());

        List<Map<String, Object>> pendingOrders = isShipper
                ? List.of()
                : jdbc.queryForList("""
                    SELECT o.order_id, o.customer_id, o.order_status, o.order_date, o.total_amount, o.note,
                           c.full_name AS customer_name, c.phone AS customer_phone, c.address_text,
                           COALESCE(SUM(od.ordered_qty), 0) AS total_bags,
                           COALESCE(SUM(od.ordered_qty * p.unit_weight_kg), 0) AS total_weight_kg,
                           GROUP_CONCAT(CONCAT(od.ordered_qty, ' bao ', p.product_code) SEPARATOR ' · ') AS items_summary
                    FROM orders o
                    JOIN customers c ON c.customer_id = o.customer_id
                    LEFT JOIN order_details od ON od.order_id = o.order_id
                    LEFT JOIN products p ON p.product_id = od.product_id
                    WHERE o.order_status IN ('PENDING', 'AWAITING_CONFIRMATION')
                    GROUP BY o.order_id, o.customer_id, o.order_status, o.order_date, o.total_amount, o.note, c.full_name, c.phone, c.address_text
                    ORDER BY o.order_id DESC
                """);

        List<Map<String, Object>> trips = isShipper
                ? jdbc.queryForList("""
                    SELECT t.trip_id, t.trip_code, t.shipper_id, t.trip_date, t.trip_status,
                           t.payment_amount, t.payment_status,
                           u.full_name AS shipper_name, u.phone AS shipper_phone
                    FROM trips t JOIN users u ON u.user_id = t.shipper_id
                    WHERE t.shipper_id = ?
                    ORDER BY t.trip_id DESC
                """, principal.userId())
                : jdbc.queryForList("""
                    SELECT t.trip_id, t.trip_code, t.shipper_id, t.trip_date, t.trip_status,
                           t.payment_amount, t.payment_status,
                           u.full_name AS shipper_name, u.phone AS shipper_phone
                    FROM trips t JOIN users u ON u.user_id = t.shipper_id
                    ORDER BY t.trip_id DESC
                """);

        for (Map<String, Object> trip : trips) {
            Long tripId = ((Number) trip.get("trip_id")).longValue();
            trip.put("stops", jdbc.queryForList("""
                SELECT ts.stop_id, ts.trip_id, ts.order_id, ts.stop_order, ts.stop_status, ts.fail_reason, ts.delivered_at,
                       o.total_amount, o.note AS order_note,
                       c.full_name AS customer_name, c.phone AS customer_phone, c.address_text,
                       COALESCE(SUM(od.ordered_qty), 0) AS ordered_qty,
                       COALESCE(SUM(COALESCE(od.delivered_qty, od.ordered_qty)), 0) AS delivered_qty,
                       COALESCE(SUM(COALESCE(od.delivered_qty, od.ordered_qty) * od.unit_price), 0) AS actual_amount,
                       GROUP_CONCAT(CONCAT(p.product_name, ' (', od.ordered_qty, ' bao)') SEPARATOR ' · ') AS product_summary
                FROM trip_stops ts
                JOIN orders o ON o.order_id = ts.order_id
                JOIN customers c ON c.customer_id = o.customer_id
                LEFT JOIN order_details od ON od.order_id = o.order_id
                LEFT JOIN products p ON p.product_id = od.product_id
                WHERE ts.trip_id = ?
                GROUP BY ts.stop_id, ts.trip_id, ts.order_id, ts.stop_order, ts.stop_status, ts.fail_reason, ts.delivered_at,
                         o.total_amount, o.note, c.full_name, c.phone, c.address_text
                ORDER BY ts.stop_order ASC
            """, tripId));
        }

        List<Map<String, Object>> shippers = jdbc.queryForList("""
            SELECT u.user_id, u.full_name, u.phone
            FROM users u JOIN roles r ON r.role_id = u.role_id
            WHERE r.role_code = 'SHIPPER' AND u.is_active = TRUE
        """);

        return Map.of("pendingOrders", pendingOrders, "trips", trips, "shippers", shippers);
    }

    @PostMapping("/orders")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    @Transactional
    @SuppressWarnings("unchecked")
    public Map<String, Object> createDeliveryOrder(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long customerId = ((Number) body.get("customerId")).longValue();
        String note = String.valueOf(body.getOrDefault("note", "Đơn giao xe tải từ POS")).trim();
        List<Map<String, Object>> items = (List<Map<String, Object>>) body.get("items");
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Đơn hàng phải có ít nhất 1 mặt hàng.");
        }

        long totalAmount = 0;
        for (Map<String, Object> item : items) {
            int qty = ((Number) item.get("qty")).intValue();
            long unitPrice = ((Number) item.get("unitPrice")).longValue();
            totalAmount += qty * unitPrice;
        }

        jdbc.update("""
            INSERT INTO orders (customer_id, order_source, order_status, payment_status, order_date, total_amount, note, created_by, confirmed_by, confirmed_at)
            VALUES (?, 'PHONE', 'PENDING', 'DEBT', ?, ?, ?, ?, ?, UTC_TIMESTAMP())
        """, customerId, LocalDate.now(), totalAmount, note, principal.userId(), principal.userId());
        Long orderId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        for (Map<String, Object> item : items) {
            Long productId = ((Number) item.get("productId")).longValue();
            int qty = ((Number) item.get("qty")).intValue();
            long unitPrice = ((Number) item.get("unitPrice")).longValue();
            jdbc.update("""
                INSERT INTO order_details (order_id, product_id, ordered_qty, unit_price)
                VALUES (?, ?, ?, ?)
            """, orderId, productId, qty, unitPrice);
        }

        auditService.log(principal.userId(), "CREATE_ORDER", "orders", orderId, request.getRemoteAddr());
        return Map.of("orderId", orderId, "message", "Đã tạo đơn giao xe tải #ORD-" + orderId + " thành công!");
    }

    @PostMapping("/trips")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    @Transactional
    @SuppressWarnings("unchecked")
    public Map<String, Object> createTrip(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long shipperId = ((Number) body.get("shipperId")).longValue();
        long paymentAmount = body.get("paymentAmount") != null ? ((Number) body.get("paymentAmount")).longValue() : 450000L;
        List<Number> orderIds = (List<Number>) body.get("orderIds");
        if (orderIds == null || orderIds.isEmpty()) {
            throw new IllegalArgumentException("Cần chọn ít nhất 1 đơn hàng để xếp chuyến.");
        }

        // Verify selected user has role SHIPPER
        Integer isShipper = jdbc.queryForObject("""
            SELECT COUNT(*) FROM users u JOIN roles r ON r.role_id = u.role_id
            WHERE u.user_id = ? AND r.role_code = 'SHIPPER' AND u.is_active = TRUE
        """, Integer.class, shipperId);
        if (isShipper == null || isShipper == 0) {
            throw new IllegalArgumentException("Tài khoản được chọn không phải là Tài xế giao hàng.");
        }

        String tripCode = "CH-" + (1000 + (int) (System.currentTimeMillis() % 8999));
        jdbc.update("""
            INSERT INTO trips (trip_code, shipper_id, trip_date, trip_status, payment_amount, payment_status, created_by)
            VALUES (?, ?, ?, 'ACTIVE', ?, 'UNPAID', ?)
        """, tripCode, shipperId, LocalDate.now(), paymentAmount, principal.userId());
        Long tripId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        int stopOrder = 1;
        for (Number oid : orderIds) {
            long orderId = oid.longValue();
            jdbc.update("INSERT INTO trip_stops (trip_id, order_id, stop_order, stop_status) VALUES (?, ?, ?, 'PENDING')",
                    tripId, orderId, stopOrder++);
            jdbc.update("UPDATE orders SET order_status = 'DELIVERING' WHERE order_id = ?", orderId);
        }

        auditService.log(principal.userId(), "CREATE_TRIP", "trips", tripId, request.getRemoteAddr());
        return Map.of("tripId", tripId, "tripCode", tripCode, "message", "Đã xếp chuyến " + tripCode + " thành công!");
    }

    @PostMapping("/stops/{stopId}/status")
    @PreAuthorize("hasAnyRole('ADMIN','SHIPPER')")
    @Transactional
    public Map<String, Object> updateStopStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long stopId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        String status = String.valueOf(body.getOrDefault("status", "")).toUpperCase();
        Map<String, Object> stop = jdbc.queryForMap("""
            SELECT ts.stop_id, ts.trip_id, ts.order_id, t.shipper_id, o.customer_id, o.total_amount
            FROM trip_stops ts
            JOIN trips t ON t.trip_id = ts.trip_id
            JOIN orders o ON o.order_id = ts.order_id
            WHERE ts.stop_id = ?
        """, stopId);

        Long shipperId = ((Number) stop.get("shipper_id")).longValue();
        if ("SHIPPER".equals(principal.roleCode()) && !principal.userId().equals(shipperId)) {
            throw new SecurityException("Bạn chỉ có thể cập nhật điểm giao thuộc chuyến xe của mình.");
        }

        Long orderId = ((Number) stop.get("order_id")).longValue();
        Long customerId = ((Number) stop.get("customer_id")).longValue();

        if ("DELIVERED".equals(status)) {
            jdbc.update("UPDATE trip_stops SET stop_status = 'DELIVERED', delivered_at = UTC_TIMESTAMP() WHERE stop_id = ?", stopId);
            jdbc.update("UPDATE order_details SET delivered_qty = ordered_qty WHERE order_id = ?", orderId);
            jdbc.update("UPDATE orders SET order_status = 'DELIVERED' WHERE order_id = ?", orderId);

            // Deduct stock for each order line
            List<Map<String, Object>> details = jdbc.queryForList(
                    "SELECT product_id, ordered_qty, unit_price FROM order_details WHERE order_id = ?", orderId
            );
            long actualTotal = 0;
            for (Map<String, Object> d : details) {
                Long productId = ((Number) d.get("product_id")).longValue();
                int qty = ((Number) d.get("ordered_qty")).intValue();
                long price = ((Number) d.get("unit_price")).longValue();
                actualTotal += qty * price;
                jdbc.update("""
                    INSERT INTO stock_movements (product_id, farm_id, qty_change, reason, order_id, note, created_by)
                    VALUES (?, NULL, ?, 'SALE', ?, 'Giao hàng thành công tận trại', ?)
                """, productId, -qty, orderId, principal.userId());
                jdbc.update("UPDATE inventories SET quantity = GREATEST(0, quantity - ?), version = version + 1 WHERE product_id = ? AND location_key = 0",
                        qty, productId);
            }

            // Source B auto-commit into main_ledgers (created_by = NULL per DB chk_ml_creator!)
            Integer alreadyInLedger = jdbc.queryForObject("SELECT COUNT(*) FROM main_ledgers WHERE order_id = ?", Integer.class, orderId);
            if (alreadyInLedger == null || alreadyInLedger == 0) {
                jdbc.update("""
                    INSERT INTO main_ledgers (customer_id, transaction_type, amount, source_type, order_id, note, created_by, transaction_date)
                    VALUES (?, 'DEBT', ?, 'DELIVERY_SUCCESS', ?, ?, NULL, ?)
                """, customerId, actualTotal > 0 ? actualTotal : ((Number) stop.get("total_amount")).longValue(),
                        orderId, "Giao hàng tận trại · Đơn #ORD-" + orderId, LocalDate.now());
            }

            auditService.log(principal.userId(), "STOP_DELIVERED", "trip_stops", stopId, request.getRemoteAddr());
            return Map.of("message", "Đã xác nhận giao đủ hàng và tự động ghi vào Sổ chính!");
        } else if ("MISMATCH_QTY".equals(status)) {
            int deliveredQty = body.get("deliveredQty") != null ? ((Number) body.get("deliveredQty")).intValue() : 0;
            String note = String.valueOf(body.getOrDefault("note", "Giao chênh lệch số lượng")).trim();
            jdbc.update("UPDATE trip_stops SET stop_status = 'MISMATCH_QTY', delivered_at = UTC_TIMESTAMP() WHERE stop_id = ?", stopId);
            jdbc.update("UPDATE order_details SET delivered_qty = ? WHERE order_id = ?", deliveredQty, orderId);
            jdbc.update("UPDATE orders SET order_status = 'MISMATCH_QTY', note = ? WHERE order_id = ?", note, orderId);
            auditService.notifyAdmin("DELIVERY_MISMATCH", "Đơn #ORD-" + orderId + " giao lệch số bao cần chủ đại lý xác nhận", "ORDER", orderId);
            return Map.of("message", "Đã báo lệch số lượng về cửa hàng chờ chủ đại lý chốt sổ!");
        } else {
            String failReason = String.valueOf(body.getOrDefault("failReason", "Khách hẹn giao lại sau")).trim();
            if (failReason.isEmpty()) failReason = "Khách hẹn giao lại sau";
            jdbc.update("UPDATE trip_stops SET stop_status = 'FAILED', fail_reason = ? WHERE stop_id = ?", failReason, stopId);
            jdbc.update("UPDATE orders SET order_status = 'FAILED' WHERE order_id = ?", orderId);
            return Map.of("message", "Đã ghi nhận hẹn giao lại cho đơn #ORD-" + orderId + ".");
        }
    }

    @PostMapping("/stops/{stopId}/resolve-mismatch")
    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public Map<String, Object> resolveMismatch(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long stopId,
            HttpServletRequest request
    ) {
        Map<String, Object> stop = jdbc.queryForMap("""
            SELECT ts.order_id, o.customer_id,
                   COALESCE(SUM(COALESCE(od.delivered_qty, od.ordered_qty) * od.unit_price), 0) AS actual_amount,
                   COALESCE(SUM(COALESCE(od.delivered_qty, od.ordered_qty)), 0) AS delivered_bags
            FROM trip_stops ts
            JOIN orders o ON o.order_id = ts.order_id
            JOIN order_details od ON od.order_id = o.order_id
            WHERE ts.stop_id = ?
            GROUP BY ts.order_id, o.customer_id
        """, stopId);

        Long orderId = ((Number) stop.get("order_id")).longValue();
        Long customerId = ((Number) stop.get("customer_id")).longValue();
        long actualAmount = ((Number) stop.get("actual_amount")).longValue();
        int deliveredBags = ((Number) stop.get("delivered_bags")).intValue();

        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM main_ledgers WHERE order_id = ?", Integer.class, orderId);
        if (exists != null && exists > 0) {
            throw new IllegalStateException("Đơn hàng này đã được chốt vào Sổ chính trước đó.");
        }

        jdbc.update("""
            INSERT INTO main_ledgers (customer_id, transaction_type, amount, source_type, order_id, note, created_by, transaction_date)
            VALUES (?, 'DEBT', ?, 'DELIVERY_MISMATCH_MANUAL', ?, ?, ?, ?)
        """, customerId, actualAmount, orderId, "Chốt giao lệch · Thực nhận " + deliveredBags + " bao (#ORD-" + orderId + ")", admin.userId(), LocalDate.now());
        Long ledgerId = jdbc.queryForObject("SELECT LAST_INSERT_ID()", Long.class);

        jdbc.update("""
            INSERT INTO ledger_audit_logs (ledger_id, admin_id, action, new_amount, note)
            VALUES (?, ?, 'MANUAL_DELIVERY_ENTRY', ?, ?)
        """, ledgerId, admin.userId(), actualAmount, "Chốt số lượng thực nhận cho đơn #ORD-" + orderId);

        jdbc.update("UPDATE trip_stops SET stop_status = 'DELIVERED' WHERE stop_id = ?", stopId);
        jdbc.update("UPDATE orders SET order_status = 'DELIVERED' WHERE order_id = ?", orderId);

        auditService.log(admin.userId(), "RESOLVE_MISMATCH", "main_ledgers", ledgerId, request.getRemoteAddr());
        return Map.of("ledgerId", ledgerId, "message", "Đã chốt đơn lệch vào Sổ chính (#SC-" + ledgerId + ")!");
    }
}
