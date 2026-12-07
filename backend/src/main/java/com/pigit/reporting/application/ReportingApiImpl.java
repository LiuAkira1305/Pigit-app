package com.pigit.reporting.application;

import com.pigit.reporting.ReportingApi;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class ReportingApiImpl implements ReportingApi {

    private final ReportingService reportingService;

    public ReportingApiImpl(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @Override
    public List<Map<String, Object>> debtAging() {
        return reportingService.debtAging();
    }

    @Override
    public List<Map<String, Object>> farmProfit() {
        return reportingService.farmProfit();
    }
}
