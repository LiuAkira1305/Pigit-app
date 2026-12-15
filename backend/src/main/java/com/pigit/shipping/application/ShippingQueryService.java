package com.pigit.shipping.application;

import com.pigit.identity.UserPrincipal;
import com.pigit.reporting.ReportingApi;
import org.springframework.stereotype.Service;

import com.pigit.shipping.web.dto.ShippingDtos.LogisticsOverviewResponse;

import java.util.List;
import java.util.Map;

/**
 * Shipping overview is a cross-module read model — delegated to reporting.
 */
@Service
public class ShippingQueryService {

    private final ReportingApi reportingApi;

    public ShippingQueryService(ReportingApi reportingApi) {
        this.reportingApi = reportingApi;
    }

  @SuppressWarnings({"unchecked", "rawtypes"})
    public LogisticsOverviewResponse overview(UserPrincipal principal) {
        Map<String, Object> raw = "SHIPPER".equals(principal.roleCode())
                ? reportingApi.logisticsOverviewForShipper(principal.userId())
                : reportingApi.logisticsOverview();
        return new LogisticsOverviewResponse(
                (List) raw.get("pendingOrders"),
                (List) raw.get("trips"),
                (List) raw.get("shippers")
        );
    }
}
