package com.pigit.shipping.infrastructure;

import com.pigit.shipping.ShipperTripSummary;
import com.pigit.shipping.web.dto.response.PendingOrderResponse;
import com.pigit.shipping.web.dto.response.ShipperOptionResponse;
import com.pigit.shipping.web.dto.response.TripResponse;
import com.pigit.shipping.web.dto.response.TripStopResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class ShippingRepository {

    public record StopAccessInfo(Long stopId, Long tripId, Long orderId, Long shipperId) {
    }

    public record MismatchStopContext(Long orderId, Long customerId, long actualAmount, int deliveredBags) {
    }

    private record TripHeaderRow(
            Long tripId,
            String tripCode,
            Long shipperId,
            LocalDate tripDate,
            String tripStatus,
            Long paymentAmount,
            String paymentStatus,
            String shipperName,
            String shipperPhone
    ) {
    }

    private static final String TRIP_HEADER_SELECT = """
            SELECT t.trip_id, t.trip_code, t.shipper_id, t.trip_date, t.trip_status,
                   t.payment_amount, t.payment_status,
                   u.full_name AS shipper_name, u.phone AS shipper_phone
            FROM trips t
            JOIN users u ON u.user_id = t.shipper_id
            """;

    private static final String SHIPPER_TRIP_SUMMARY_SELECT = """
            SELECT t.trip_id, t.trip_code, t.trip_date, t.trip_status, t.payment_amount, t.payment_status,
                   u.full_name AS shipper_name,
                   (SELECT COUNT(*) FROM trip_stops ts WHERE ts.trip_id = t.trip_id) AS stop_count
            FROM trips t
            JOIN users u ON u.user_id = t.shipper_id
            """;

    private final JdbcTemplate jdbc;

    public ShippingRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<PendingOrderResponse> listPendingOrders() {
        return jdbc.query("""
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
                GROUP BY o.order_id, o.customer_id, o.order_status, o.order_date, o.total_amount, o.note,
                         c.full_name, c.phone, c.address_text
                ORDER BY o.order_id DESC
                """, (rs, rowNum) -> new PendingOrderResponse(
                rs.getLong("order_id"),
                rs.getLong("customer_id"),
                rs.getString("order_status"),
                toLocalDate(rs.getDate("order_date")),
                rs.getLong("total_amount"),
                rs.getString("note"),
                rs.getString("customer_name"),
                rs.getString("customer_phone"),
                rs.getString("address_text"),
                rs.getLong("total_bags"),
                rs.getBigDecimal("total_weight_kg"),
                rs.getString("items_summary")
        ));
    }

    public List<TripResponse> listTrips(Long shipperIdOrNull) {
        List<TripHeaderRow> headers = shipperIdOrNull != null
                ? jdbc.query(
                        TRIP_HEADER_SELECT + " WHERE t.shipper_id = ? ORDER BY t.trip_id DESC",
                        (rs, rowNum) -> mapTripHeader(rs),
                        shipperIdOrNull
                )
                : jdbc.query(
                        TRIP_HEADER_SELECT + " ORDER BY t.trip_id DESC",
                        (rs, rowNum) -> mapTripHeader(rs)
                );

        if (headers.isEmpty()) {
            return List.of();
        }

        List<Long> tripIds = headers.stream().map(TripHeaderRow::tripId).toList();
        Map<Long, List<TripStopResponse>> stopsByTripId = loadStopsByTripIds(tripIds);

        return headers.stream()
                .map(h -> new TripResponse(
                        h.tripId(),
                        h.tripCode(),
                        h.shipperId(),
                        h.tripDate(),
                        h.tripStatus(),
                        h.paymentAmount(),
                        h.paymentStatus(),
                        h.shipperName(),
                        h.shipperPhone(),
                        stopsByTripId.getOrDefault(h.tripId(), List.of())
                ))
                .toList();
    }

    public List<ShipperOptionResponse> listActiveShippers() {
        return jdbc.query("""
                SELECT u.user_id, u.full_name, u.phone
                FROM users u
                JOIN roles r ON r.role_id = u.role_id
                WHERE r.role_code = 'SHIPPER' AND u.is_active = TRUE
                """, (rs, rowNum) -> new ShipperOptionResponse(
                rs.getLong("user_id"),
                rs.getString("full_name"),
                rs.getString("phone")
        ));
    }

    public List<ShipperTripSummary> listShipperTripSummaries(Long shipperIdOrNull) {
        if (shipperIdOrNull != null) {
            return jdbc.query(
                    SHIPPER_TRIP_SUMMARY_SELECT + " WHERE t.shipper_id = ? ORDER BY t.trip_id DESC",
                    (rs, rowNum) -> mapShipperTripSummary(rs),
                    shipperIdOrNull
            );
        }
        return jdbc.query(
                SHIPPER_TRIP_SUMMARY_SELECT + " ORDER BY t.trip_id DESC",
                (rs, rowNum) -> mapShipperTripSummary(rs)
        );
    }

    public Optional<StopAccessInfo> findStopAccessInfo(long stopId) {
        List<StopAccessInfo> rows = jdbc.query("""
                SELECT ts.stop_id, ts.trip_id, ts.order_id, t.shipper_id
                FROM trip_stops ts
                JOIN trips t ON t.trip_id = ts.trip_id
                WHERE ts.stop_id = ?
                """, (rs, rowNum) -> new StopAccessInfo(
                rs.getLong("stop_id"),
                rs.getLong("trip_id"),
                rs.getLong("order_id"),
                rs.getLong("shipper_id")
        ), stopId);
        return rows.stream().findFirst();
    }

    public Optional<MismatchStopContext> findMismatchStopContext(long stopId) {
        List<MismatchStopContext> rows = jdbc.query("""
                SELECT ts.order_id, o.customer_id,
                       COALESCE(SUM(COALESCE(od.delivered_qty, od.ordered_qty) * od.unit_price), 0) AS actual_amount,
                       COALESCE(SUM(COALESCE(od.delivered_qty, od.ordered_qty)), 0) AS delivered_bags
                FROM trip_stops ts
                JOIN orders o ON o.order_id = ts.order_id
                JOIN order_details od ON od.order_id = o.order_id
                WHERE ts.stop_id = ?
                GROUP BY ts.order_id, o.customer_id
                """, (rs, rowNum) -> new MismatchStopContext(
                rs.getLong("order_id"),
                rs.getLong("customer_id"),
                rs.getLong("actual_amount"),
                rs.getInt("delivered_bags")
        ), stopId);
        return rows.stream().findFirst();
    }

    private Map<Long, List<TripStopResponse>> loadStopsByTripIds(List<Long> tripIds) {
        String placeholders = String.join(",", Collections.nCopies(tripIds.size(), "?"));
        String sql = """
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
                WHERE ts.trip_id IN (%s)
                GROUP BY ts.stop_id, ts.trip_id, ts.order_id, ts.stop_order, ts.stop_status, ts.fail_reason, ts.delivered_at,
                         o.total_amount, o.note, c.full_name, c.phone, c.address_text
                ORDER BY ts.trip_id DESC, ts.stop_order ASC
                """.formatted(placeholders);

        List<TripStopResponse> stops = jdbc.query(sql, (rs, rowNum) -> mapTripStop(rs), tripIds.toArray());
        Map<Long, List<TripStopResponse>> grouped = new LinkedHashMap<>();
        for (TripStopResponse stop : stops) {
            grouped.computeIfAbsent(stop.tripId(), ignored -> new ArrayList<>()).add(stop);
        }
        return grouped;
    }

    private TripHeaderRow mapTripHeader(ResultSet rs) throws SQLException {
        Long paymentAmount = rs.getObject("payment_amount") != null ? rs.getLong("payment_amount") : null;
        return new TripHeaderRow(
                rs.getLong("trip_id"),
                rs.getString("trip_code"),
                rs.getLong("shipper_id"),
                toLocalDate(rs.getDate("trip_date")),
                rs.getString("trip_status"),
                paymentAmount,
                rs.getString("payment_status"),
                rs.getString("shipper_name"),
                rs.getString("shipper_phone")
        );
    }

    private TripStopResponse mapTripStop(ResultSet rs) throws SQLException {
        return new TripStopResponse(
                rs.getLong("stop_id"),
                rs.getLong("trip_id"),
                rs.getLong("order_id"),
                rs.getInt("stop_order"),
                rs.getString("stop_status"),
                rs.getString("fail_reason"),
                toLocalDateTime(rs.getTimestamp("delivered_at")),
                rs.getLong("total_amount"),
                rs.getString("order_note"),
                rs.getString("customer_name"),
                rs.getString("customer_phone"),
                rs.getString("address_text"),
                rs.getLong("ordered_qty"),
                rs.getLong("delivered_qty"),
                rs.getLong("actual_amount"),
                rs.getString("product_summary")
        );
    }

    private ShipperTripSummary mapShipperTripSummary(ResultSet rs) throws SQLException {
        Long paymentAmount = rs.getObject("payment_amount") != null ? rs.getLong("payment_amount") : null;
        return new ShipperTripSummary(
                rs.getLong("trip_id"),
                rs.getString("trip_code"),
                toLocalDate(rs.getDate("trip_date")),
                rs.getString("trip_status"),
                paymentAmount,
                rs.getString("payment_status"),
                rs.getString("shipper_name"),
                rs.getLong("stop_count")
        );
    }

    private static LocalDate toLocalDate(Date date) {
        return date != null ? date.toLocalDate() : null;
    }

    private static LocalDateTime toLocalDateTime(Timestamp timestamp) {
        return timestamp != null ? timestamp.toLocalDateTime() : null;
    }
}
