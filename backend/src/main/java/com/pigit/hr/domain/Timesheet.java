package com.pigit.hr.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "timesheets")
public class Timesheet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "timesheet_id")
    private Long timesheetId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "work_date", nullable = false)
    private LocalDate workDate;

    @Column(name = "morning_worked", nullable = false)
    private Boolean morningWorked = Boolean.FALSE;

    @Column(name = "afternoon_worked", nullable = false)
    private Boolean afternoonWorked = Boolean.FALSE;

    @Column(name = "hours_worked", precision = 4, scale = 2)
    private BigDecimal hoursWorked;

    @Column(name = "overtime_hours", nullable = false, precision = 4, scale = 2)
    private BigDecimal overtimeHours = BigDecimal.ZERO;

    @Column(name = "farm_id")
    private Long farmId;

    @Column(name = "note", length = 255)
    private String note;

    @Column(name = "recorded_by", nullable = false)
    private Long recordedBy;

    protected Timesheet() {
    }

    public Timesheet(
            Long userId,
            LocalDate workDate,
            boolean morningWorked,
            boolean afternoonWorked,
            BigDecimal hoursWorked,
            BigDecimal overtimeHours,
            Long farmId,
            String note,
            Long recordedBy
    ) {
        this.userId = userId;
        this.workDate = workDate;
        updateEntry(morningWorked, afternoonWorked, hoursWorked, overtimeHours, farmId, note, recordedBy);
    }

    public void updateEntry(
            boolean morningWorked,
            boolean afternoonWorked,
            BigDecimal hoursWorked,
            BigDecimal overtimeHours,
            Long farmId,
            String note,
            Long recordedBy
    ) {
        this.morningWorked = morningWorked;
        this.afternoonWorked = afternoonWorked;
        this.hoursWorked = hoursWorked;
        this.overtimeHours = overtimeHours != null ? overtimeHours : BigDecimal.ZERO;
        this.farmId = farmId;
        this.note = note;
        this.recordedBy = recordedBy;
    }

    public Long getTimesheetId() {
        return timesheetId;
    }

    public Long getUserId() {
        return userId;
    }

    public LocalDate getWorkDate() {
        return workDate;
    }

    public Boolean getMorningWorked() {
        return morningWorked;
    }

    public Boolean getAfternoonWorked() {
        return afternoonWorked;
    }

    public BigDecimal getHoursWorked() {
        return hoursWorked;
    }

    public BigDecimal getOvertimeHours() {
        return overtimeHours;
    }

    public Long getFarmId() {
        return farmId;
    }

    public String getNote() {
        return note;
    }

    public Long getRecordedBy() {
        return recordedBy;
    }
}
