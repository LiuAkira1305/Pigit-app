package com.pigit.farm.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDate;

@Entity
@Table(name = "pig_deaths")
public class PigDeath {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "death_id")
    private Long deathId;

    @Column(name = "allocation_id", nullable = false)
    private Long allocationId;

    @Column(name = "dead_qty", nullable = false)
    private Integer deadQty;

    @Column(name = "reason", length = 500)
    private String reason;

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(name = "reported_by", nullable = false)
    private Long reportedBy;

    protected PigDeath() {
    }

    public PigDeath(Long allocationId, Integer deadQty, String reason, LocalDate reportDate, Long reportedBy) {
        this.allocationId = allocationId;
        this.deadQty = deadQty;
        this.reason = reason;
        this.reportDate = reportDate;
        this.reportedBy = reportedBy;
    }

    @PrePersist
    void onCreate() {
        if (this.reportDate == null) {
            this.reportDate = LocalDate.now();
        }
    }

    public Long getDeathId() {
        return deathId;
    }

    public Long getAllocationId() {
        return allocationId;
    }

    public Integer getDeadQty() {
        return deadQty;
    }

    public String getReason() {
        return reason;
    }

    public LocalDate getReportDate() {
        return reportDate;
    }

    public Long getReportedBy() {
        return reportedBy;
    }
}
