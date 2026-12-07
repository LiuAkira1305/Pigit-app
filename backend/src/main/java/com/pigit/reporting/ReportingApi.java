package com.pigit.reporting;

import java.util.List;
import java.util.Map;

/**
 * Read-only cross-module reporting gateway (lightweight CQRS).
 */
public interface ReportingApi {

    List<Map<String, Object>> debtAging();

    List<Map<String, Object>> farmProfit();
}
