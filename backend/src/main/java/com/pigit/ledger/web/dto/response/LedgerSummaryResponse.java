package com.pigit.ledger.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Tổng hợp số liệu công nợ và sổ chính")
public record LedgerSummaryResponse(
        @Schema(description = "Tổng dư nợ hiện tại của toàn bộ khách hàng (VNĐ)", example = "125000000")
        Long totalDebt,

        @Schema(description = "Tổng phát sinh nợ (VNĐ)", example = "300000000")
        Long totalDebit,

        @Schema(description = "Tổng tiền khách đã thanh toán (VNĐ)", example = "175000000")
        Long totalPaid,

        @Schema(description = "Số lượng bút toán điều chỉnh bởi Admin", example = "3")
        Long adjustCount,

        @Schema(description = "Số lượng khách hàng đang hoạt động", example = "24")
        Long customerCount
) {
}
