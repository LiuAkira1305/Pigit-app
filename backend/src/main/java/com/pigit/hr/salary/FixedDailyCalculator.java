package com.pigit.hr.salary;

import org.springframework.stereotype.Component;

@Component
public class FixedDailyCalculator implements SalaryCalculator {

    @Override
    public String salaryType() {
        return "FIXED_DAILY";
    }

    @Override
    public long calculate(SalaryInput input) {
        double hourlyRate = input.baseRate() / input.standardHoursPerDay();
        double regular = input.totalWorkDays() * input.baseRate();
        double overtime = input.overtimeHours() * hourlyRate * input.overtimeMultiplier();
        return Math.round(regular + overtime);
    }
}