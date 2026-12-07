package com.pigit.shipping.application;

import com.pigit.identity.IdentityApi;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
public class PayShipperTripService {

    private final JdbcTemplate jdbc;
    private final IdentityApi identityApi;

    public PayShipperTripService(JdbcTemplate jdbc, IdentityApi identityApi) {
        this.jdbc = jdbc;
        this.identityApi = identityApi;
    }

    public void pay(Long adminUserId, Long tripId, String ip) {
        jdbc.update("""
                UPDATE trips
                SET payment_status = 'PAID', paid_at = UTC_TIMESTAMP(), paid_by = ?,
                    payment_amount = COALESCE(payment_amount, 400000)
                WHERE trip_id = ?
                """, adminUserId, tripId);
        identityApi.audit(adminUserId, "PAY_SHIPPER_TRIP", "trips", tripId, ip);
    }
}