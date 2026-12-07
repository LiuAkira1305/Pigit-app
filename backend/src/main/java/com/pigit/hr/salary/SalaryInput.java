package com.pigit.hr.salary;

public record SalaryInput(
        double totalWorkDays,
        double totalHours,
        double overtimeHours,
        long baseRate,
        double overtimeMultiplier,
        double standardHoursPerDay
) {}