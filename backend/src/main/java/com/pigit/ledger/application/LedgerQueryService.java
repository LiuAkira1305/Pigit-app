package com.pigit.ledger.application;

import com.pigit.ledger.infrastructure.DraftLedgerRepository;
import com.pigit.ledger.infrastructure.LedgerAuditLogRepository;
import com.pigit.ledger.infrastructure.MainLedgerRepository;
import com.pigit.ledger.web.dto.response.DebtSummaryResponse;
import com.pigit.ledger.web.dto.response.DraftLedgerItemResponse;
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
        return new DebtSummaryResponse(
                reportingApi.debtAging(),
                reportingApi.farmProfit()
        );
    }
}
