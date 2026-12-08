package com.pigit.shipping.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.LedgerApi;
import com.pigit.sales.SalesApi;
import com.pigit.shipping.domain.TripStop;
import com.pigit.shipping.infrastructure.ShippingRepository;
import com.pigit.shipping.infrastructure.TripStopJpaRepository;
import com.pigit.shipping.web.dto.response.ResolveMismatchResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ResolveMismatchService {

    private final ShippingRepository shippingRepository;
    private final TripStopJpaRepository tripStopJpaRepository;
    private final LedgerApi ledgerApi;
    private final SalesApi salesApi;
    private final IdentityApi identityApi;

    public ResolveMismatchService(
            ShippingRepository shippingRepository,
            TripStopJpaRepository tripStopJpaRepository,
            LedgerApi ledgerApi,
            SalesApi salesApi,
            IdentityApi identityApi
    ) {
        this.shippingRepository = shippingRepository;
        this.tripStopJpaRepository = tripStopJpaRepository;
        this.ledgerApi = ledgerApi;
        this.salesApi = salesApi;
        this.identityApi = identityApi;
    }

    @Transactional
    public ResolveMismatchResponse resolve(Long adminId, long stopId, String ip) {
        ShippingRepository.MismatchStopContext context = shippingRepository.findMismatchStopContext(stopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy điểm giao hàng."));

        if (ledgerApi.hasLedgerForOrder(context.orderId())) {
            throw new IllegalStateException("Đơn hàng này đã được chốt vào Sổ chính trước đó.");
        }

        Long ledgerId = ledgerApi.postManualDeliveryMismatch(
                context.customerId(),
                context.orderId(),
                context.actualAmount(),
                "Chốt giao lệch · Thực nhận " + context.deliveredBags() + " bao (#ORD-" + context.orderId() + ")",
                adminId
        );

        TripStop stop = tripStopJpaRepository.findById(stopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy điểm giao hàng."));
        stop.resolveDelivered();
        tripStopJpaRepository.save(stop);

        salesApi.finalizeMismatchDelivery(context.orderId());
        identityApi.audit(adminId, "RESOLVE_MISMATCH", "main_ledgers", ledgerId, ip);
        return new ResolveMismatchResponse(ledgerId, "Đã chốt đơn lệch vào Sổ chính (#SC-" + ledgerId + ")!");
    }
}
