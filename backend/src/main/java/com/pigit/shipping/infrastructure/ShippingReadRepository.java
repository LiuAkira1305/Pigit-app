package com.pigit.shipping.infrastructure;

import com.pigit.shipping.ShippingApi;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

/**
 * Read-only queries over {@code trips} and {@code trip_stops} (no cross-module joins).
 */
@Repository
public class ShippingReadRepository {

    private static final RowMapper<ShippingApi.TripView> TRIP_MAPPER = (rs, rowNum) ->
            new ShippingApi.TripView(
                    rs.getLong("trip_id"),
                    rs.getString("trip_code"),
                    rs.getLong("shipper_id"),
                    rs.getDate("trip_date").toLocalDate(),
                    rs.getString("trip_status"),
                    rs.getObject("payment_amount") != null ? rs.getLong("payment_amount") : null,
                    rs.getString("payment_status"),
                    rs.getInt("stop_count")
            );

    private static final RowMapper<ShippingApi.TripStopView> STOP_MAPPER = (rs, rowNum) ->
            new ShippingApi.TripStopView(
                    rs.getLong("stop_id"),
                    rs.getLong("trip_id"),
                    rs.getLong("order_id"),
                    rs.getInt("stop_order"),
                    rs.getString("stop_status"),
                    rs.getString("fail_reason"),
                    toInstant(rs.getTimestamp("delivered_at"))
            );

    private final JdbcTemplate jdbc;

    public ShippingReadRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<ShippingApi.TripView> listAllTrips() {
        return jdbc.query("""
                        SELECT t.trip_id, t.trip_code, t.shipper_id, t.trip_date, t.trip_status,
                               t.payment_amount, t.payment_status,
                               (SELECT COUNT(*) FROM trip_stops ts WHERE ts.trip_id = t.trip_id) AS stop_count
                        FROM trips t
                        ORDER BY t.trip_id DESC
                        """,
                TRIP_MAPPER);
    }

    public List<ShippingApi.TripView> listTripsForShipper(Long shipperId) {
        return jdbc.query("""
                        SELECT t.trip_id, t.trip_code, t.shipper_id, t.trip_date, t.trip_status,
                               t.payment_amount, t.payment_status,
                               (SELECT COUNT(*) FROM trip_stops ts WHERE ts.trip_id = t.trip_id) AS stop_count
                        FROM trips t
                        WHERE t.shipper_id = ?
                        ORDER BY t.trip_id DESC
                        """,
                TRIP_MAPPER,
                shipperId);
    }

    public List<ShippingApi.TripStopView> listStopsForTrip(Long tripId) {
        return jdbc.query("""
                        SELECT stop_id, trip_id, order_id, stop_order, stop_status, fail_reason, delivered_at
                        FROM trip_stops
                        WHERE trip_id = ?
                        ORDER BY stop_order ASC
                        """,
                STOP_MAPPER,
                tripId);
    }

    private static Instant toInstant(Timestamp timestamp) {
        return timestamp != null ? timestamp.toInstant() : null;
    }
}