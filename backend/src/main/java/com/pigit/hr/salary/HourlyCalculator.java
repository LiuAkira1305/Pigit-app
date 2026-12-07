package com.pigit.hr.salary;

import org.springframework.stereotype.Component;

@Component
public class HourlyCalculator implements SalaryCalculator {

    @Override
    public String salaryType() {
        return "HOURLY";
    }

    @Override
    public long calculate(SalaryInput input) {
        double regular = input.totalHours() * input.baseRate();
        double overtime = input.overtimeHours() * input.baseRate() * input.overtimeMultiplier();
        return Math.round(regular + overtime);
    }
}