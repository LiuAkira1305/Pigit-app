package com.pigit.shipping.application;

import com.pigit.identity.UserPrincipal;
import com.pigit.shipping.infrastructure.ShippingRepository;
import com.pigit.shipping.web.dto.response.PendingOrderResponse;
import com.pigit.shipping.web.dto.response.ShipperOptionResponse;
import com.pigit.shipping.web.dto.response.ShippingOverviewResponse;
import com.pigit.shipping.web.dto.response.TripResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ShippingQueryService {

    private final ShippingRepository shippingRepository;

    public ShippingQueryService(ShippingRepository shippingRepository) {
        this.shippingRepository = shippingRepository;
    }

    @Transactional(readOnly = true)
    public ShippingOverviewResponse overview(UserPrincipal principal) {
        boolean isShipper = "SHIPPER".equals(principal.roleCode());

        List<PendingOrderResponse> pendingOrders = isShipper
                ? List.of()
                : shippingRepository.listPendingOrders();

        List<TripResponse> trips = shippingRepository.listTrips(isShipper ? principal.userId() : null);
        List<ShipperOptionResponse> shippers = shippingRepository.listActiveShippers();

        return new ShippingOverviewResponse(pendingOrders, trips, shippers);
    }
}
