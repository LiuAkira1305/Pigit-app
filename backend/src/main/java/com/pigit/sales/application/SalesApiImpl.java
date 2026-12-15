package com.pigit.sales.application;

import com.pigit.sales.OrderSnapshot;
import com.pigit.sales.SalesApi;
import com.pigit.sales.domain.Order;
import com.pigit.sales.domain.OrderStatus;
import com.pigit.sales.domain.PaymentStatus;
import com.pigit.sales.infrastructure.OrderJpaRepository;
import com.pigit.sales.web.dto.SalesDtos.CreatePhoneOrderRequest;
import com.pigit.sales.web.dto.SalesDtos.OrderItemRequest;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shared.time.BusinessClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Pure Sales module boundary — manages Order/OrderDetail state transitions ONLY.
 * Orchestration of warehouse deduction and ledger posting belongs to the shipping module.
 */
@Service
public class SalesApiImpl implements SalesApi {

    private final OrderJpaRepository orderRepo;
    private final CreateOrderHandler createOrderHandler;
    private final BusinessClock clock;

    public SalesApiImpl(
            OrderJpaRepository orderRepo,
            CreateOrderHandler createOrderHandler,
            BusinessClock clock
    ) {
        this.orderRepo = orderRepo;
        this.createOrderHandler = createOrderHandler;
        this.clock = clock;
    }

    @Override
    @Transactional
    @SuppressWarnings("unchecked")
    public Long createPhoneOrder(Long actorUserId, Map<String, Object> body, String ip) {
        Long customerId = ((Number) body.get("customerId")).longValue();
        PaymentStatus paymentStatus = body.get("paymentStatus") != null
                ? PaymentStatus.valueOf(String.valueOf(body.get("paymentStatus")).trim().toUpperCase())
                : PaymentStatus.DEBT;
        LocalDate expectedReceiveDate = body.get("expectedReceiveDate") != null
                && !String.valueOf(body.get("expectedReceiveDate")).isBlank()
                ? LocalDate.parse(String.valueOf(body.get("expectedReceiveDate")).trim())
                : null;
        String note = body.get("note") != null ? String.valueOf(body.get("note")) : null;

        List<Map<String, Object>> rawItems = (List<Map<String, Object>>) body.get("items");
        if (rawItems == null || rawItems.isEmpty()) {
            throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Đơn hàng phải có ít nhất 1 mặt hàng.");
        }
        List<OrderItemRequest> items = new ArrayList<>();
        for (Map<String, Object> item : rawItems) {
            items.add(new OrderItemRequest(
                    ((Number) item.get("productId")).longValue(),
                    ((Number) item.get("qty")).intValue(),
                    ((Number) item.get("unitPrice")).longValue()
            ));
        }

        return createOrderHandler.handle(
                actorUserId,
                new CreatePhoneOrderRequest(customerId, paymentStatus, expectedReceiveDate, note, items),
                ip
        );
    }

    @Override
    @Transactional
    public OrderSnapshot recordDelivered(Long orderId) {
        Order order = loadForUpdate(orderId);
        order.markDeliveredFull(clock.now());
        orderRepo.save(order);
        return toSnapshot(order);
    }

    @Override
    @Transactional
    public void markDelivering(Long orderId) {
        Order order = loadForUpdate(orderId);
        order.markDelivering(clock.now());
        orderRepo.save(order);
    }

    @Override
    @Transactional
    public OrderSnapshot markMismatch(Long orderId, Map<Long, Integer> deliveredByProductId, String note) {
        Order order = loadForUpdate(orderId);
        order.markMismatch(deliveredByProductId, note, clock.now());
        orderRepo.save(order);
        return toSnapshot(order);
    }

    @Override
    @Transactional
    public void markFailed(Long orderId) {
        Order order = loadForUpdate(orderId);
        order.markFailed(clock.now());
        orderRepo.save(order);
    }

    @Override
    @Transactional
    public OrderSnapshot finalizeMismatchDelivery(Long orderId) {
        Order order = loadForUpdate(orderId);
        order.finalizeMismatchDelivery(clock.now());
        orderRepo.save(order);
        return toSnapshot(order);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderSnapshot getOrder(Long orderId) {
        return toSnapshot(load(orderId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderSnapshot> listOrdersByStatuses(List<String> statuses) {
        List<OrderStatus> parsed = statuses.stream().map(OrderStatus::valueOf).toList();
        return orderRepo.findByOrderStatusInOrderByOrderIdDesc(parsed).stream().map(this::toSnapshot).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrderSnapshot> listOrdersForCustomer(Long customerId) {
        return orderRepo.findByCustomerIdOrderByOrderIdDesc(customerId).stream().map(this::toSnapshot).toList();
    }

    private Order load(Long orderId) {
        return orderRepo.findByIdWithDetails(orderId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy đơn hàng #" + orderId));
    }

    private Order loadForUpdate(Long orderId) {
        return orderRepo.findByIdForUpdate(orderId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy đơn hàng #" + orderId));
    }

    private OrderSnapshot toSnapshot(Order order) {
        List<OrderSnapshot.OrderLine> lines = order.getDetails().stream()
                .map(d -> new OrderSnapshot.OrderLine(
                        d.getProductId(),
                        d.getOrderedQty(),
                        d.getDeliveredQty(),
                        d.getUnitPrice()
                ))
                .toList();
        return new OrderSnapshot(
                order.getOrderId(),
                order.getCustomerId(),
                order.getTotalAmount(),
                order.getPaymentStatus().name(),
                order.getOrderStatus().name(),
                lines
        );
    }
}
