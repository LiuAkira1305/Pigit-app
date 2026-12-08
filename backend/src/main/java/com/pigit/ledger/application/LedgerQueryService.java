package com.pigit.ledger.application;

import com.pigit.ledger.infrastructure.DraftLedgerRepository;
import com.pigit.ledger.infrastructure.LedgerAuditLogRepository;
import com.pigit.ledger.infrastructure.MainLedgerRepository;
import com.pigit.ledger.web.dto.response.DebtAgingItemResponse;
import com.pigit.ledger.web.dto.response.DebtSummaryResponse;
import com.pigit.ledger.web.dto.response.DraftLedgerItemResponse;
import com.pigit.ledger.web.dto.response.FarmProfitItemResponse;
import com.pigit.ledger.web.dto.response.LedgerAuditLogResponse;
import com.pigit.ledger.web.dto.response.LedgerOverviewResponse;
import com.pigit.reporting.ReportingApi;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LedgerQueryService {

    private final MainLedgerRepository mainLedgerRepository;
    private final DraftLedgerRepository draftLedgerRepository;
    private final LedgerAuditLogRepository ledgerAuditLogRepository;
    private final ReportingApi reportingApi;

    public LedgerQueryService(
            MainLedgerRepository mainLedgerRepository,
            DraftLedgerRepository draftLedgerRepository,
            LedgerAuditLogRepository ledgerAuditLogRepository,
            ReportingApi reportingApi
    ) {
        this.mainLedgerRepository = mainLedgerRepository;
        this.draftLedgerRepository = draftLedgerRepository;
        this.ledgerAuditLogRepository = ledgerAuditLogRepository;
        this.reportingApi = reportingApi;
    }

    public LedgerOverviewResponse listLedgersWithSummary() {
        return new LedgerOverviewResponse(
                mainLedgerRepository.getSummary(),
                mainLedgerRepository.listRecentEntries()
        );
    }

    public List<LedgerAuditLogResponse> auditLogs() {
        return ledgerAuditLogRepository.listRecentLogs();
    }

    public List<DraftLedgerItemResponse> listDrafts() {
        return draftLedgerRepository.listDrafts();
    }

    public DebtSummaryResponse debtAndFinance() {
        List<DebtAgingItemResponse> agingDebts = reportingApi.debtAging().stream()
                .map(d -> new DebtAgingItemResponse(
                        d.customerId(),
                        d.fullName(),
                        d.phone(),
                        d.addressText(),
                        d.creditLimit(),
                        d.note(),
                        d.totalDebt(),
                        d.totalPaid(),
                        d.bucket0To30(),
                        d.bucket31To60(),
                        d.bucket61To90(),
                        d.bucketOver90()
                ))
                .toList();

        List<FarmProfitItemResponse> farmProfit = reportingApi.farmProfit().stream()
                .map(f -> new FarmProfitItemResponse(
                        f.allocationId(),
                        f.penName(),
                        f.farmName(),
                        f.batchCode(),
                        f.initialQty(),
                        f.currentQty(),
                        f.status(),
                        f.revenue(),
                        f.seedCost(),
                        f.feedCost(),
                        f.medicineCost(),
                        f.laborCost()
                ))
                .toList();

        return new DebtSummaryResponse(agingDebts, farmProfit);
    }
}
