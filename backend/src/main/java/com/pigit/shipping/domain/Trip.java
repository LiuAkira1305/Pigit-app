package com.pigit.shipping.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "trips")
public class Trip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "trip_id")
    private Long tripId;

    @Column(name = "trip_code", nullable = false, length = 20)
    private String tripCode;

    @Column(name = "shipper_id", nullable = false)
    private Long shipperId;

    @Column(name = "trip_date", nullable = false)
    private LocalDate tripDate;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "trip_status", nullable = false, length = 30)
    private String tripStatus = "ACTIVE";

    @Column(name = "payment_amount")
    private Long paymentAmount;

    @Column(name = "payment_status", nullable = false, length = 20)
    private String paymentStatus = "UNPAID";

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(name = "paid_by")
    private Long paidBy;

    @Column(name = "created_by", nullable = false)
    private Long createdBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected Trip() {
    }

    public Trip(
            String tripCode,
            Long shipperId,
            LocalDate tripDate,
            Long paymentAmount,
            Long createdBy,
            LocalDateTime createdAt
    ) {
        this.tripCode = tripCode;
        this.shipperId = shipperId;
        this.tripDate = tripDate;
        this.tripStatus = "ACTIVE";
        this.paymentAmount = paymentAmount;
        this.paymentStatus = "UNPAID";
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }

    public void markPaid(Long adminUserId, LocalDateTime paidAt) {
        this.paymentStatus = "PAID";
        this.paidAt = paidAt;
        this.paidBy = adminUserId;
        if (this.paymentAmount == null) {
            this.paymentAmount = 400000L;
        }
    }

    public Long getTripId() {
        return tripId;
    }

    public String getTripCode() {
        return tripCode;
    }

    public Long getShipperId() {
        return shipperId;
    }

    public LocalDate getTripDate() {
        return tripDate;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public String getTripStatus() {
        return tripStatus;
    }

    public Long getPaymentAmount() {
        return paymentAmount;
    }

    public String getPaymentStatus() {
        return paymentStatus;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public Long getPaidBy() {
        return paidBy;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
