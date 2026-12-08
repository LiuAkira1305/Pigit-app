package com.pigit.reporting.application;

import com.pigit.reporting.DebtAgingReport;
import com.pigit.reporting.FarmProfitReport;
import com.pigit.reporting.infrastructure.ReportingRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ReportingService {

    private final ReportingRepository reportingRepository;

    public ReportingService(ReportingRepository reportingRepository) {
        this.reportingRepository = reportingRepository;
    }

    public List<DebtAgingReport> debtAging() {
        return reportingRepository.findDebtAging();
    }

    public List<FarmProfitReport> farmProfit() {
        return reportingRepository.findFarmProfit();
    }
}