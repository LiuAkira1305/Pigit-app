package com.pigit.farm.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "pig_health_reports")
public class PigHealthReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "health_id")
    private Long healthId;

    @Column(name = "allocation_id", nullable = false)
    private Long allocationId;

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(name = "sick_qty", nullable = false)
    private Integer sickQty;

    @Column(name = "symptoms", length = 500)
    private String symptoms;

    @Column(name = "status", nullable = false, length = 30)
    private String status = "NEEDS_RESOLUTION";

    @Column(name = "reported_by", nullable = false)
    private Long reportedBy;

    @Column(name = "resolved_by")
    private Long resolvedBy;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "treatment_note", length = 500)
    private String treatmentNote;

    @Column(name = "treatment_cost", nullable = false)
    private Long treatmentCost = 0L;

    protected PigHealthReport() {
    }

    public PigHealthReport(Long allocationId, LocalDate reportDate, Integer sickQty, String symptoms, Long reportedBy) {
        this.allocationId = allocationId;
        this.reportDate = reportDate;
        this.sickQty = sickQty;
        this.symptoms = symptoms;
        this.status = "NEEDS_RESOLUTION";
        this.reportedBy = reportedBy;
        this.treatmentCost = 0L;
    }

    @PrePersist
    void onCreate() {
        if (this.reportDate == null) {
            this.reportDate = LocalDate.now();
        }
        if (this.status == null || this.status.isBlank()) {
            this.status = "NEEDS_RESOLUTION";
        }
        if (this.treatmentCost == null) {
            this.treatmentCost = 0L;
        }
    }

    public void resolve(String treatmentNote, Long treatmentCost, Long resolvedBy, LocalDateTime resolvedAt) {
        this.status = "RESOLVED";
        this.treatmentNote = treatmentNote;
        this.treatmentCost = treatmentCost;
        this.resolvedBy = resolvedBy;
        this.resolvedAt = resolvedAt;
    }

    public Long getHealthId() {
        return healthId;
    }

    public Long getAllocationId() {
        return allocationId;
    }

    public LocalDate getReportDate() {
        return reportDate;
    }

    public Integer getSickQty() {
        return sickQty;
    }

    public String getSymptoms() {
        return symptoms;
    }

    public String getStatus() {
        return status;
    }

    public Long getReportedBy() {
        return reportedBy;
    }

    public Long getResolvedBy() {
        return resolvedBy;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public String getTreatmentNote() {
        return treatmentNote;
    }

    public Long getTreatmentCost() {
        return treatmentCost;
    }
}
