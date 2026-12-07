package com.pigit.hr.salary;

public interface SalaryCalculator {

    String salaryType();

    long calculate(SalaryInput input);
}