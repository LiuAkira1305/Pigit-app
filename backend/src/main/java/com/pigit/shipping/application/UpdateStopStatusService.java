package com.pigit.shipping.application;

import com.pigit.identity.IdentityApi;
import com.pigit.sales.SalesApi;
import com.pigit.shipping.domain.TripStop;
import com.pigit.shipping.infrastructure.ShippingRepository;
import com.pigit.shipping.infrastructure.TripStopJpaRepository;
import com.pigit.shipping.web.dto.request.UpdateStopStatusRequest;
import com.pigit.shipping.web.dto.response.ShippingActionResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
public class UpdateStopStatusService {

    private final ShippingRepository shippingRepository;
    private final TripStopJpaRepository tripStopJpaRepository;
    private final SalesApi salesApi;
    private final IdentityApi identityApi;

    public UpdateStopStatusService(
            ShippingRepository shippingRepository,
            TripStopJpaRepository tripStopJpaRepository,
            SalesApi salesApi,
            IdentityApi identityApi
    ) {
        this.shippingRepository = shippingRepository;
        this.tripStopJpaRepository = tripStopJpaRepository;
        this.salesApi = salesApi;
        this.identityApi = identityApi;
    }

    @Transactional
    public ShippingActionResponse update(
            Long actorUserId,
            String actorRole,
            long stopId,
            UpdateStopStatusRequest request,
            String ip
    ) {
        String status = request.status() != null ? request.status().trim().toUpperCase() : "";
        ShippingRepository.StopAccessInfo accessInfo = shippingRepository.findStopAccessInfo(stopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy điểm giao hàng."));

        if ("SHIPPER".equals(actorRole) && !actorUserId.equals(accessInfo.shipperId())) {
            throw new SecurityException("Bạn chỉ có thể cập nhật điểm giao thuộc chuyến xe của mình.");
        }

        TripStop stop = tripStopJpaRepository.findById(stopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy điểm giao hàng."));
        Long orderId = accessInfo.orderId();

        if ("DELIVERED".equals(status)) {
            stop.markDelivered(LocalDateTime.now(ZoneOffset.UTC));
            tripStopJpaRepository.save(stop);
            salesApi.recordDelivered(orderId, actorUserId);
            identityApi.audit(actorUserId, "STOP_DELIVERED", "trip_stops", stopId, ip);
            return new ShippingActionResponse("Đã xác nhận giao đủ hàng và tự động ghi vào Sổ chính!");
        }

        if ("MISMATCH_QTY".equals(status)) {
            int deliveredQty = request.deliveredQty() != null ? request.deliveredQty() : 0;
            String note = request.note() != null && !request.note().isBlank()
                    ? request.note().trim()
                    : "Giao chênh lệch số lượng";
            stop.markMismatch(LocalDateTime.now(ZoneOffset.UTC));
            tripStopJpaRepository.save(stop);
            salesApi.markMismatch(orderId, deliveredQty, note);
            return new ShippingActionResponse("Đã báo lệch số lượng về cửa hàng chờ chủ đại lý chốt sổ!");
        }

        String failReason = request.failReason() != null && !request.failReason().isBlank()
                ? request.failReason().trim()
                : "Khách hẹn giao lại sau";
        stop.markFailed(failReason);
        tripStopJpaRepository.save(stop);
        salesApi.markFailed(orderId);
        return new ShippingActionResponse("Đã ghi nhận hẹn giao lại cho đơn #ORD-" + orderId + ".");
    }
}
