package com.pigit.reporting;

import java.util.List;
import java.util.Map;

/**
 * Read-only cross-module reporting gateway (lightweight CQRS).
 */
public interface ReportingApi {

    List<Map<String, Object>> debtAging();

    List<Map<String, Object>> farmProfit();

    Map<String, Object> dashboard();

    List<Map<String, Object>> customerPurchases();

    List<Map<String, Object>> customersWithBalances();

    Map<String, Object> portalForCustomer(Long customerId);

    Map<String, Object> hrOverview();

    Map<String, Object> logisticsOverview();

    Map<String, Object> logisticsOverviewForShipper(Long shipperId);

    List<Map<String, Object>> activeFarms();
}
