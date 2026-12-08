package com.pigit.ledger.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;
import java.util.Map;

@Schema(description = "Tổng hợp tuổi nợ khách hàng và lợi nhuận trang trại")
public record DebtSummaryResponse(
        @Schema(description = "Danh sách công nợ và tuổi nợ theo khách hàng")
        List<Map<String, Object>> agingDebts,

        @Schema(description = "Báo cáo lợi nhuận theo từng trang trại")
        List<Map<String, Object>> farmProfit
) {
}
