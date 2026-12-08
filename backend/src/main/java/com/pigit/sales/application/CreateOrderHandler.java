package com.pigit.sales.application;

import com.pigit.identity.IdentityApi;
import com.pigit.sales.domain.Order;
import com.pigit.sales.domain.OrderDetail;
import com.pigit.sales.infrastructure.OrderDetailJpaRepository;
import com.pigit.sales.infrastructure.OrderJpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class CreateOrderHandler {

    private final OrderJpaRepository orderJpaRepository;
    private final OrderDetailJpaRepository orderDetailJpaRepository;
    private final IdentityApi identityApi;

    public CreateOrderHandler(
            OrderJpaRepository orderJpaRepository,
            OrderDetailJpaRepository orderDetailJpaRepository,
            IdentityApi identityApi
    ) {
        this.orderJpaRepository = orderJpaRepository;
        this.orderDetailJpaRepository = orderDetailJpaRepository;
        this.identityApi = identityApi;
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public Long handle(Long actorUserId, Map<String, Object> body, String ip) {
        Object rawCustomerId = body.get("customerId");
        if (!(rawCustomerId instanceof Number customerNumber)) {
            throw new IllegalArgumentException("Mã khách hàng không hợp lệ.");
        }
        Long customerId = customerNumber.longValue();

        Object rawNote = body.get("note");
        String note = rawNote != null ? String.valueOf(rawNote).trim() : "Đơn giao xe tải từ POS";

        List<Map<String, Object>> items = (List<Map<String, Object>>) body.get("items");
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Đơn hàng phải có ít nhất 1 mặt hàng.");
        }

        long totalAmount = 0;
        for (Map<String, Object> item : items) {
            int qty = ((Number) item.get("qty")).intValue();
            long unitPrice = ((Number) item.get("unitPrice")).longValue();
            totalAmount += qty * unitPrice;
        }

        Order order = orderJpaRepository.save(new Order(
                customerId,
                "PHONE",
                "PENDING",
                "DEBT",
                LocalDate.now(),
                totalAmount,
                note,
                actorUserId,
                actorUserId,
                LocalDateTime.now(ZoneOffset.UTC)
        ));
        Long orderId = order.getOrderId();

        List<OrderDetail> details = new ArrayList<>(items.size());
        for (Map<String, Object> item : items) {
            Long productId = ((Number) item.get("productId")).longValue();
            int qty = ((Number) item.get("qty")).intValue();
            long unitPrice = ((Number) item.get("unitPrice")).longValue();
            details.add(new OrderDetail(orderId, productId, qty, unitPrice));
        }
        orderDetailJpaRepository.saveAll(details);

        identityApi.audit(actorUserId, "CREATE_ORDER", "orders", orderId, ip);
        return orderId;
    }
}
