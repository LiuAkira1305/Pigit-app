package com.pigit.hr.salary;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class SalaryCalculatorResolver {

    private final Map<String, SalaryCalculator> byType;

    public SalaryCalculatorResolver(List<SalaryCalculator> calculators) {
        this.byType = calculators.stream().collect(Collectors.toMap(SalaryCalculator::salaryType, Function.identity()));
    }

    public SalaryCalculator resolve(String salaryType) {
        SalaryCalculator calculator = byType.get(salaryType);
        if (calculator == null) {
            throw new IllegalArgumentException("Không hỗ trợ loại lương: " + salaryType);
        }
        return calculator;
    }
}