package com.pigit.hr.salary;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SalaryCalculatorTest {

    private final FixedDailyCalculator fixedDaily = new FixedDailyCalculator();
    private final HourlyCalculator hourly = new HourlyCalculator();

    @Test
    void fixedDaily_includesOvertimeAtHourlyEquivalent() {
        // base 800_000 / 8h = 100_000/h; 22 days + 4 OT hours @ 1.5x
        long amount = fixedDaily.calculate(new SalaryInput(
                22.0, 0.0, 4.0, 800_000L, 1.5, 8.0
        ));
        assertThat(amount).isEqualTo(Math.round(22 * 800_000 + 4 * 100_000 * 1.5));
    }

    @Test
    void hourly_paysHoursPlusOvertimeMultiplier() {
        long amount = hourly.calculate(new SalaryInput(
                0.0, 160.0, 10.0, 50_000L, 1.5, 8.0
        ));
        assertThat(amount).isEqualTo(Math.round(160 * 50_000 + 10 * 50_000 * 1.5));
    }

    @Test
    void resolver_mapsKnownTypes() {
        SalaryCalculatorResolver resolver = new SalaryCalculatorResolver(
                java.util.List.of(fixedDaily, hourly)
        );
        assertThat(resolver.resolve("FIXED_DAILY")).isSameAs(fixedDaily);
        assertThat(resolver.resolve("HOURLY")).isSameAs(hourly);
    }
}
