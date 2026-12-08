package com.pigit.ledger.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Yêu cầu hủy phiếu nháp")
public record CancelDraftRequest(
        @Schema(description = "Lý do hủy phiếu nháp", example = "Chủ đại lý hủy phiếu nháp")
        String reason
) {
}
