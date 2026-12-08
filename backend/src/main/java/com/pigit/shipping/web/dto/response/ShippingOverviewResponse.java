package com.pigit.shipping.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Dữ liệu tổng quan giao vận & điều phối xe")
public record ShippingOverviewResponse(
        @Schema(description = "Danh sách đơn hàng chờ xếp chuyến")
        List<PendingOrderResponse> pendingOrders,

        @Schema(description = "Danh sách chuyến xe giao hàng")
        List<TripResponse> trips,

        @Schema(description = "Danh sách tài xế giao hàng")
        List<ShipperOptionResponse> shippers
) {
}
