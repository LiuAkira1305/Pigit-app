package com.pigit.shipping;

import com.pigit.identity.IdentityApi;
import com.pigit.identity.UserPrincipal;
import com.pigit.ledger.LedgerApi;
import com.pigit.sales.SalesApi;
import com.pigit.shipping.application.CreateTripService;
import com.pigit.shipping.application.PayShipperTripService;
import com.pigit.shipping.application.ResolveMismatchService;
import com.pigit.shipping.application.ShippingQueryService;
import com.pigit.shipping.application.UpdateStopStatusService;
import com.pigit.shipping.domain.Trip;
import com.pigit.shipping.domain.TripStop;
import com.pigit.shipping.infrastructure.ShippingRepository;
import com.pigit.shipping.infrastructure.TripJpaRepository;
import com.pigit.shipping.infrastructure.TripStopJpaRepository;
import com.pigit.shipping.web.dto.request.CreateTripRequest;
import com.pigit.shipping.web.dto.request.UpdateStopStatusRequest;
import com.pigit.shipping.web.dto.response.CreateTripResponse;
import com.pigit.shipping.web.dto.response.PendingOrderResponse;
import com.pigit.shipping.web.dto.response.ResolveMismatchResponse;
import com.pigit.shipping.web.dto.response.ShipperOptionResponse;
import com.pigit.shipping.web.dto.response.ShippingActionResponse;
import com.pigit.shipping.web.dto.response.ShippingOverviewResponse;
import com.pigit.shipping.web.dto.response.TripResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShippingServiceTest {

    @Mock
    private TripJpaRepository tripJpaRepository;
    @Mock
    private TripStopJpaRepository tripStopJpaRepository;
    @Mock
    private ShippingRepository shippingRepository;
    @Mock
    private SalesApi salesApi;
    @Mock
    private IdentityApi identityApi;
    @Mock
    private LedgerApi ledgerApi;

    @Test
    void createTripSavesTripAndStopsAndMarksOrdersDelivering() {
        CreateTripService service = new CreateTripService(tripJpaRepository, tripStopJpaRepository, salesApi, identityApi);
        when(identityApi.isShipper(4L)).thenReturn(true);
        when(tripJpaRepository.save(any(Trip.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CreateTripRequest request = new CreateTripRequest(4L, 500000L, List.of(101L, 102L));
        CreateTripResponse response = service.create(1L, request, "127.0.0.1");

        assertNotNull(response.tripCode());
        assertTrue(response.tripCode().startsWith("CH-"));
        assertTrue(response.message().contains(response.tripCode()));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<TripStop>> stopsCaptor = ArgumentCaptor.forClass(List.class);
        verify(tripStopJpaRepository).saveAll(stopsCaptor.capture());
        assertEquals(2, stopsCaptor.getValue().size());
        assertEquals(1, stopsCaptor.getValue().get(0).getStopOrder());
        assertEquals(2, stopsCaptor.getValue().get(1).getStopOrder());

        verify(salesApi).markDelivering(101L);
        verify(salesApi).markDelivering(102L);
        verify(identityApi).audit(eq(1L), eq("CREATE_TRIP"), eq("trips"), any(), eq("127.0.0.1"));
    }

    @Test
    void payShipperTripMarksPaidWithDefaultAmountWhenNull() {
        PayShipperTripService service = new PayShipperTripService(tripJpaRepository, identityApi);
        Trip trip = new Trip("CH-1001", 4L, LocalDate.now(), null, 1L, LocalDateTime.now());
        when(tripJpaRepository.findById(5L)).thenReturn(Optional.of(trip));

        service.pay(1L, 5L, "127.0.0.1");

        assertEquals("PAID", trip.getPaymentStatus());
        assertEquals(400000L, trip.getPaymentAmount());
        assertEquals(1L, trip.getPaidBy());
        verify(tripJpaRepository).save(trip);
        verify(identityApi).audit(1L, "PAY_SHIPPER_TRIP", "trips", 5L, "127.0.0.1");
    }

    @Test
    void updateStopStatusRejectsOtherShipper() {
        UpdateStopStatusService service = new UpdateStopStatusService(
                shippingRepository, tripStopJpaRepository, salesApi, identityApi
        );
        when(shippingRepository.findStopAccessInfo(15L))
                .thenReturn(Optional.of(new ShippingRepository.StopAccessInfo(15L, 5L, 101L, 4L)));

        UpdateStopStatusRequest request = new UpdateStopStatusRequest("DELIVERED", null, null, null);

        assertThrows(SecurityException.class, () -> service.update(99L, "SHIPPER", 15L, request, "127.0.0.1"));
        verifyNoInteractions(tripStopJpaRepository, salesApi);
    }

    @Test
    void updateStopStatusMarksDeliveredAndRecordsSale() {
        UpdateStopStatusService service = new UpdateStopStatusService(
                shippingRepository, tripStopJpaRepository, salesApi, identityApi
        );
        TripStop stop = new TripStop(5L, 101L, 1);
        when(shippingRepository.findStopAccessInfo(15L))
                .thenReturn(Optional.of(new ShippingRepository.StopAccessInfo(15L, 5L, 101L, 4L)));
        when(tripStopJpaRepository.findById(15L)).thenReturn(Optional.of(stop));

        ShippingActionResponse response = service.update(
                4L, "SHIPPER", 15L, new UpdateStopStatusRequest("DELIVERED", null, null, null), "127.0.0.1"
        );

        assertEquals("DELIVERED", stop.getStopStatus());
        assertNotNull(stop.getDeliveredAt());
        assertTrue(response.message().contains("Sổ chính"));
        verify(tripStopJpaRepository).save(stop);
        verify(salesApi).recordDelivered(101L, 4L);
        verify(identityApi).audit(4L, "STOP_DELIVERED", "trip_stops", 15L, "127.0.0.1");
    }

    @Test
    void resolveMismatchPostsLedgerAndFinalizesStop() {
        ResolveMismatchService service = new ResolveMismatchService(
                shippingRepository, tripStopJpaRepository, ledgerApi, salesApi, identityApi
        );
        TripStop stop = new TripStop(5L, 101L, 1);
        when(shippingRepository.findMismatchStopContext(15L))
                .thenReturn(Optional.of(new ShippingRepository.MismatchStopContext(101L, 12L, 2850000L, 10)));
        when(ledgerApi.hasLedgerForOrder(101L)).thenReturn(false);
        when(ledgerApi.postManualDeliveryMismatch(eq(12L), eq(101L), eq(2850000L), any(), eq(1L)))
                .thenReturn(88L);
        when(tripStopJpaRepository.findById(15L)).thenReturn(Optional.of(stop));

        ResolveMismatchResponse response = service.resolve(1L, 15L, "127.0.0.1");

        assertEquals(88L, response.ledgerId());
        assertEquals("DELIVERED", stop.getStopStatus());
        verify(tripStopJpaRepository).save(stop);
        verify(salesApi).finalizeMismatchDelivery(101L);
        verify(identityApi).audit(1L, "RESOLVE_MISMATCH", "main_ledgers", 88L, "127.0.0.1");
    }

    @Test
    void queryOverviewFiltersByShipperRole() {
        ShippingQueryService service = new ShippingQueryService(shippingRepository);
        UserPrincipal shipper = new UserPrincipal(4L, "shipper1", "Lê Văn C", "SHIPPER", "Tài xế", true);
        List<TripResponse> trips = List.of(new TripResponse(
                5L, "CH-1001", 4L, LocalDate.now(), "ACTIVE", 450000L, "UNPAID", "Lê Văn C", "0905", List.of()
        ));
        List<ShipperOptionResponse> shippers = List.of(new ShipperOptionResponse(4L, "Lê Văn C", "0905"));

        when(shippingRepository.listTrips(4L)).thenReturn(trips);
        when(shippingRepository.listActiveShippers()).thenReturn(shippers);

        ShippingOverviewResponse shipperOverview = service.overview(shipper);
        assertTrue(shipperOverview.pendingOrders().isEmpty());
        assertEquals(1, shipperOverview.trips().size());

        UserPrincipal admin = new UserPrincipal(1L, "admin", "Admin", "ADMIN", "Chủ đại lý", true);
        when(shippingRepository.listPendingOrders()).thenReturn(List.of(new PendingOrderResponse(
                101L, 12L, "PENDING", LocalDate.now(), 5700000L, "Ghi chú",
                "Trại A", "0905", "Hòa Vang", 20L, BigDecimal.valueOf(500), "20 bao CAM-01"
        )));
        when(shippingRepository.listTrips(null)).thenReturn(trips);

        ShippingOverviewResponse adminOverview = service.overview(admin);
        assertEquals(1, adminOverview.pendingOrders().size());
    }
}
