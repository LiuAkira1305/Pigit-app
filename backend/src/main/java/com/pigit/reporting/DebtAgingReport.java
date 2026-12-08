package com.pigit.reporting;

public record DebtAgingReport(
        Long customerId,
        String fullName,
        String phone,
        String addressText,
        Long creditLimit,
        String note,
        Long totalDebt,
        Long totalPaid,
        Long bucket0To30,
        Long bucket31To60,
        Long bucket61To90,
        Long bucketOver90
) {
}
