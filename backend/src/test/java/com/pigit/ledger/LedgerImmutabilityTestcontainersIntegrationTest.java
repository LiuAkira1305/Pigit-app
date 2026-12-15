package com.pigit.ledger;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pigit.identity.UserPrincipal;
import com.pigit.sales.application.OrderService;
import com.pigit.sales.domain.PaymentStatus;
import com.pigit.sales.web.dto.SalesDtos.CreatePhoneOrderRequest;
import com.pigit.sales.web.dto.SalesDtos.OrderItemRequest;
import com.pigit.sales.web.dto.SalesDtos.OrderResponse;
import com.pigit.shipping.application.CompleteTripService;
import com.pigit.shipping.application.CreateTripService;
import com.pigit.shipping.application.UpdateStopStatusService;
import com.pigit.shipping.web.dto.ShippingDtos.CreateTripRequest;
import com.pigit.shipping.web.dto.ShippingDtos.TripIdMessageResponse;
import com.pigit.shipping.web.dto.ShippingDtos.UpdateStopStatusRequest;
import com.pigit.support.MysqlIntegrationTest;
import com.pigit.support.MysqlTestcontainers;
import com.pigit.support.TestAuthSupport;
import com.pigit.warehouse.application.ProductCatalogService;
import com.pigit.warehouse.application.StockIntakeService;
import com.pigit.warehouse.domain.Category;
import com.pigit.warehouse.domain.Supplier;
import com.pigit.warehouse.web.dto.WarehouseDtos.CategoryRequest;
import com.pigit.warehouse.web.dto.WarehouseDtos.CreateProductRequest;
import com.pigit.warehouse.web.dto.WarehouseDtos.StockIntakeLineRequest;
import com.pigit.warehouse.web.dto.WarehouseDtos.StockIntakeRequest;
import com.pigit.warehouse.web.dto.WarehouseDtos.SupplierRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@MysqlIntegrationTest
class LedgerImmutabilityTestcontainersIntegrationTest extends MysqlTestcontainers {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private OrderService orderService;

    @Autowired
    private CreateTripService createTripService;

    @Autowired
    private UpdateStopStatusService updateStopStatusService;

    @Autowired
    private CompleteTripService completeTripService;

    @Autowired
    private ProductCatalogService catalogService;

    @Autowired
    private StockIntakeService intakeService;

    @Test
    void mysqlTriggers_surface409ProblemDetailViaMockMvc() throws Exception {
        Authentication adminAuth = TestAuthSupport.authForPhone(jdbc, "0905214387");
        Long customerId = jdbc.queryForObject("SELECT customer_id FROM customers ORDER BY customer_id ASC LIMIT 1", Long.class);

        var directDebtRes = mockMvc.perform(post("/api/ledgers/direct-debt")
                        .with(authentication(adminAuth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "customerId", customerId,
                                "amount", 999_000L,
                                "note", "immutability probe"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        Long ledgerId = objectMapper.readTree(directDebtRes.getResponse().getContentAsString()).get("ledgerId").asLong();

        mockMvc.perform(post("/api/__test/immutability/main-ledgers/" + ledgerId + "/update-amount")
                        .with(authentication(adminAuth))
                        .param("amount", "1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.errorCode").value("LEDGER_IMMUTABLE"));

        mockMvc.perform(delete("/api/__test/immutability/main-ledgers/" + ledgerId)
                        .with(authentication(adminAuth)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("LEDGER_IMMUTABLE"));

        long lockedStopId = seedCompletedLockedTripStop(adminAuth);

        mockMvc.perform(patch("/api/__test/immutability/trip-stops/" + lockedStopId + "/force-status")
                        .with(authentication(adminAuth))
                        .param("status", "DELIVERED"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("TRIP_LOCKED"));
    }

    private long seedCompletedLockedTripStop(Authentication adminAuth) throws Exception {
        Long adminId = ((UserPrincipal) adminAuth.getPrincipal()).userId();
        Long shipperId = jdbc.queryForObject(
                "SELECT u.user_id FROM users u JOIN roles r ON r.role_id = u.role_id WHERE r.role_code = 'SHIPPER' LIMIT 1",
                Long.class
        );
        Long customerId = jdbc.queryForObject("SELECT customer_id FROM customers ORDER BY customer_id ASC LIMIT 1", Long.class);
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        Long productId = createProductWithStock(adminId, "IMM-" + suffix, 20, 100_000L);

        OrderResponse order = orderService.createPhoneOrder(adminId, new CreatePhoneOrderRequest(
                customerId, PaymentStatus.PAID, LocalDate.of(2026, 12, 20), "Trip lock probe",
                List.of(new OrderItemRequest(productId, 1, 150_000L))
        ), "127.0.0.1");

        TripIdMessageResponse tripRes = createTripService.create(adminId, new CreateTripRequest(
                shipperId,
                100_000L,
                List.of(order.orderId())
        ), "127.0.0.1");
        Long tripId = tripRes.tripId();
        Long stopId = jdbc.queryForObject(
                "SELECT stop_id FROM trip_stops WHERE trip_id = ? AND order_id = ?",
                Long.class, tripId, order.orderId()
        );

        updateStopStatusService.update(shipperId, "SHIPPER", stopId,
                new UpdateStopStatusRequest("DELIVERED", null, null, null, null), "127.0.0.1");
        completeTripService.complete(adminId, tripId, "127.0.0.1");

        String tripStatus = jdbc.queryForObject(
                "SELECT trip_status FROM trips WHERE trip_id = ?", String.class, tripId);
        assertThat(tripStatus).isEqualTo("COMPLETED_LOCKED");
        return stopId;
    }

    private Long createProductWithStock(Long adminId, String code, int qty, long unitCost) {
        Category cat = catalogService.createCategory(adminId, new CategoryRequest("Cat-" + code), "127.0.0.1");
        Supplier sup = catalogService.createSupplier(adminId, new SupplierRequest("Sup-" + code, "0900000000"), "127.0.0.1");
        Long productId = catalogService.createProduct(adminId, new CreateProductRequest(
                code, "Product " + code, cat.getCategoryId(), sup.getSupplierId(),
                "bao", new BigDecimal("25.00"), unitCost, unitCost + 50_000L, 5
        ), "127.0.0.1").productId();
        intakeService.intake(adminId, new StockIntakeRequest(
                sup.getSupplierId(), LocalDate.of(2026, 12, 1), "Seed stock",
                List.of(new StockIntakeLineRequest(productId, qty, unitCost, null, LocalDate.of(2026, 11, 1)))
        ), "127.0.0.1");
        return productId;
    }
}