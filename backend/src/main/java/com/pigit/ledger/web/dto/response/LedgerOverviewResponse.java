package com.pigit.ledger.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Tổng quan Sổ chính và danh sách bút toán")
public record LedgerOverviewResponse(
        @Schema(description = "Số liệu tổng hợp công nợ")
        LedgerSummaryResponse summary,

        @Schema(description = "Danh sách các bút toán Sổ chính mới nhất")
        List<MainLedgerEntryResponse> entries
) {
}
