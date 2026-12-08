package com.pigit.shipping.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "trip_stops")
public class TripStop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "stop_id")
    private Long stopId;

    @Column(name = "trip_id", nullable = false)
    private Long tripId;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "stop_order", nullable = false)
    private Integer stopOrder = 1;

    @Column(name = "stop_status", nullable = false, length = 30)
    private String stopStatus = "PENDING";

    @Column(name = "fail_reason", length = 500)
    private String failReason;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    protected TripStop() {
    }

    public TripStop(Long tripId, Long orderId, Integer stopOrder) {
        this.tripId = tripId;
        this.orderId = orderId;
        this.stopOrder = stopOrder;
        this.stopStatus = "PENDING";
    }

    public void markDelivered(LocalDateTime deliveredAt) {
        this.stopStatus = "DELIVERED";
        this.deliveredAt = deliveredAt;
    }

    public void resolveDelivered() {
        this.stopStatus = "DELIVERED";
    }

    public void markMismatch(LocalDateTime deliveredAt) {
        this.stopStatus = "MISMATCH_QTY";
        this.deliveredAt = deliveredAt;
    }

    public void markFailed(String failReason) {
        this.stopStatus = "FAILED";
        this.failReason = failReason;
    }

    public Long getStopId() {
        return stopId;
    }

    public Long getTripId() {
        return tripId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public Integer getStopOrder() {
        return stopOrder;
    }

    public String getStopStatus() {
        return stopStatus;
    }

    public String getFailReason() {
        return failReason;
    }

    public LocalDateTime getDeliveredAt() {
        return deliveredAt;
    }
}
