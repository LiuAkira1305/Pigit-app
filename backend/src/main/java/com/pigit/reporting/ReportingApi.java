package com.pigit.reporting;

import java.util.List;

/**
 * Read-only cross-module reporting gateway (lightweight CQRS).
 */
public interface ReportingApi {

    List<DebtAgingReport> debtAging();

    List<FarmProfitReport> farmProfit();
}
