package com.pigit.hr.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payrolls")
public class Payroll {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "payroll_id")
    private Long payrollId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "pay_year", nullable = false)
    private Integer payYear;

    @Column(name = "pay_month", nullable = false)
    private Integer payMonth;

    @Column(name = "salary_config_id", nullable = false)
    private Long salaryConfigId;

    @Column(name = "total_work_days", nullable = false, precision = 5, scale = 1)
    private BigDecimal totalWorkDays = BigDecimal.ZERO;

    @Column(name = "total_hours", nullable = false, precision = 7, scale = 2)
    private BigDecimal totalHours = BigDecimal.ZERO;

    @Column(name = "total_overtime_hours", nullable = false, precision = 7, scale = 2)
    private BigDecimal totalOvertimeHours = BigDecimal.ZERO;

    @Column(name = "calculated_amount", nullable = false)
    private Long calculatedAmount;

    @Column(name = "adjustment_amount", nullable = false)
    private Long adjustmentAmount = 0L;

    @Column(name = "adjustment_note", length = 500)
    private String adjustmentNote;

    @Column(name = "final_amount", insertable = false, updatable = false)
    private Long finalAmount;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "DRAFT";

    @Column(name = "finalized_by")
    private Long finalizedBy;

    @Column(name = "finalized_at")
    private LocalDateTime finalizedAt;

    protected Payroll() {
    }

    public void finalizePayroll(Long adminUserId, LocalDateTime finalizedAt) {
        this.status = "FINALIZED";
        this.finalizedBy = adminUserId;
        this.finalizedAt = finalizedAt;
    }

    public Long getPayrollId() {
        return payrollId;
    }

    public Long getUserId() {
        return userId;
    }

    public Integer getPayYear() {
        return payYear;
    }

    public Integer getPayMonth() {
        return payMonth;
    }

    public Long getSalaryConfigId() {
        return salaryConfigId;
    }

    public BigDecimal getTotalWorkDays() {
        return totalWorkDays;
    }

    public BigDecimal getTotalHours() {
        return totalHours;
    }

    public BigDecimal getTotalOvertimeHours() {
        return totalOvertimeHours;
    }

    public Long getCalculatedAmount() {
        return calculatedAmount;
    }

    public Long getAdjustmentAmount() {
        return adjustmentAmount;
    }

    public String getAdjustmentNote() {
        return adjustmentNote;
    }

    public Long getFinalAmount() {
        return finalAmount;
    }

    public String getStatus() {
        return status;
    }

    public Long getFinalizedBy() {
        return finalizedBy;
    }

    public LocalDateTime getFinalizedAt() {
        return finalizedAt;
    }
}
