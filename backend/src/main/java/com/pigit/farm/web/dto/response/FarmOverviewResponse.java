package com.pigit.farm.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Tổng quan trang trại, sơ đồ chuồng, đàn heo, sức khỏe và nhật ký cho ăn")
public record FarmOverviewResponse(
        @Schema(description = "Danh sách trang trại được phân quyền")
        List<FarmItemResponse> farms,

        @Schema(description = "Danh sách ô chuồng và trạng thái đàn hiện tại")
        List<FarmPenResponse> pens,

        @Schema(description = "Danh sách các đàn heo phân bổ và chi phí/doanh thu")
        List<FarmAllocationResponse> allocations,

        @Schema(description = "Danh sách báo cáo sức khỏe đàn heo")
        List<FarmHealthReportResponse> healthReports,

        @Schema(description = "15 nhật ký cho ăn gần nhất")
        List<FarmFeedLogResponse> feedLogs
) {
}
