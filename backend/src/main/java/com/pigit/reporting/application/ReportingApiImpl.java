package com.pigit.reporting.application;

import com.pigit.reporting.DebtAgingReport;
import com.pigit.reporting.FarmProfitReport;
import com.pigit.reporting.ReportingApi;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ReportingApiImpl implements ReportingApi {

    private final ReportingService reportingService;

    public ReportingApiImpl(ReportingService reportingService) {
        this.reportingService = reportingService;
    }

    @Override
    public List<DebtAgingReport> debtAging() {
        return reportingService.debtAging();
    }

    @Override
    public List<FarmProfitReport> farmProfit() {
        return reportingService.farmProfit();
    }
}
