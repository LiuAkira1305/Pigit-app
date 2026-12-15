package com.pigit.sales.application;

import com.pigit.identity.IdentityApi;
import com.pigit.identity.UserPrincipal;
import com.pigit.sales.OrderAwaitingConfirmation;
import com.pigit.sales.domain.Order;
import com.pigit.sales.domain.OrderStatus;
import com.pigit.sales.domain.PaymentStatus;
import com.pigit.sales.infrastructure.OrderJpaRepository;
import com.pigit.sales.web.dto.SalesDtos.*;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shared.time.BusinessClock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OrderService {

    private final OrderJpaRepository orderRepo;
    private final JdbcTemplate jdbc;
    private final IdentityApi identityApi;
    private final BusinessClock clock;
    private final ApplicationEventPublisher events;

    public OrderService(
            OrderJpaRepository orderRepo,
            JdbcTemplate jdbc,
            IdentityApi identityApi,
            BusinessClock clock,
            ApplicationEventPublisher events
    ) {
        this.orderRepo = orderRepo;
        this.jdbc = jdbc;
        this.identityApi = identityApi;
        this.clock = clock;
        this.events = events;
    }

    @Transactional
    public OrderResponse createAppOrder(UserPrincipal principal, CreateAppOrderRequest req, String ip) {
        Long customerId;
        if ("CUSTOMER".equals(principal.roleCode())) {
            customerId = resolveCustomerIdForUser(principal.userId());
        } else {
            if (req.customerId() == null) {
                throw BusinessException.badRequest(ErrorCode.VALIDATION_ERROR, "Thiếu mã khách hàng.");
            }
            customerId = req.customerId();
        }

        List<Order.LineSpec> lines = req.items().stream()
                .map(i -> new Order.LineSpec(i.productId(), i.qty(), i.unitPrice()))
                .toList();

        Order order = Order.createAppOrder(
                customerId,
                req.paymentStatus() != null ? req.paymentStatus() : PaymentStatus.DEBT,
                clock.today(),
                req.expectedReceiveDate(),
                req.note(),
                principal.userId(),
                lines,
                clock.now()
        );
        Order saved = orderRepo.save(order);
        events.publishEvent(new OrderAwaitingConfirmation(
                saved.getOrderId(),
                saved.getCustomerId(),
                saved.getTotalAmount(),
                saved.getPaymentStatus().name()
        ));
        identityApi.audit(principal.userId(), "CREATE_APP_ORDER", "orders", saved.getOrderId(), ip);
        return toResponse(saved);
    }

    @Transactional
    public OrderResponse createPhoneOrder(Long actorUserId, CreatePhoneOrderRequest req, String ip) {
        List<Order.LineSpec> lines = req.items().stream()
                .map(i -> new Order.LineSpec(i.productId(), i.qty(), i.unitPrice()))
                .toList();

        Order order = Order.createPhoneOrder(
                req.customerId(),
                req.paymentStatus() != null ? req.paymentStatus() : PaymentStatus.DEBT,
                clock.today(),
                req.expectedReceiveDate(),
                req.note(),
                actorUserId,
                lines,
                clock.now()
        );
        Order saved = orderRepo.save(order);
        identityApi.audit(actorUserId, "CREATE_PHONE_ORDER", "orders", saved.getOrderId(), ip);
        return toResponse(saved);
    }

    @Transactional
    public OrderResponse confirmOrder(Long actorUserId, Long orderId, String ip) {
        Order order = orderRepo.findByIdForUpdate(orderId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy đơn hàng #" + orderId));
        order.confirm(actorUserId, clock.now());
        orderRepo.save(order);
        identityApi.audit(actorUserId, "CONFIRM_ORDER", "orders", orderId, ip);
        return toResponse(order);
    }

    @Transactional
    public OrderResponse cancelOrder(UserPrincipal principal, Long orderId, String reason, String ip) {
        Order order = orderRepo.findByIdForUpdate(orderId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy đơn hàng #" + orderId));

        if ("CUSTOMER".equals(principal.roleCode())) {
            Long customerId = resolveCustomerIdForUser(principal.userId());
            if (!customerId.equals(order.getCustomerId())) {
                throw BusinessException.forbidden("Bạn không có quyền hủy đơn hàng của khách khác.");
            }
            if (order.getOrderStatus() != OrderStatus.AWAITING_CONFIRMATION) {
                throw BusinessException.conflict(ErrorCode.CONFLICT,
                        "Khách hàng chỉ có thể hủy đơn khi đơn đang chờ xác nhận.");
            }
        }

        order.cancel(reason, clock.now());
        orderRepo.save(order);
        identityApi.audit(principal.userId(), "CANCEL_ORDER", "orders", orderId, ip);
        return toResponse(order);
    }

    @Transactional
    public OrderResponse reopenFailedOrder(Long actorUserId, Long orderId, String ip) {
        Order order = orderRepo.findByIdForUpdate(orderId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy đơn hàng #" + orderId));
        order.reopenForRedelivery(clock.now());
        orderRepo.save(order);
        identityApi.audit(actorUserId, "REOPEN_ORDER", "orders", orderId, ip);
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderPageResponse listOrders(
            UserPrincipal principal,
            OrderStatus statusFilter,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), clampPageSize(size));
        Page<Order> result;
        if ("CUSTOMER".equals(principal.roleCode())) {
            Long customerId = resolveCustomerIdForUser(principal.userId());
            result = statusFilter != null
                    ? orderRepo.findByCustomerIdAndOrderStatusOrderByOrderIdDesc(customerId, statusFilter, pageable)
                    : orderRepo.findByCustomerIdOrderByOrderIdDesc(customerId, pageable);
        } else if (statusFilter != null) {
            result = orderRepo.findByOrderStatusOrderByOrderIdDesc(statusFilter, pageable);
        } else {
            result = orderRepo.findAllByOrderByOrderIdDesc(pageable);
        }
        List<OrderResponse> content = result.getContent().stream().map(OrderService::toResponse).toList();
        return new OrderPageResponse(
                content,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages()
        );
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UserPrincipal principal, Long orderId) {
        Order order = orderRepo.findByIdWithDetails(orderId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy đơn hàng #" + orderId));
        if ("CUSTOMER".equals(principal.roleCode())) {
            Long customerId = resolveCustomerIdForUser(principal.userId());
            if (!customerId.equals(order.getCustomerId())) {
                throw BusinessException.forbidden("Bạn chỉ có thể xem đơn hàng của chính mình.");
            }
        }
        return toResponse(order);
    }

    private static int clampPageSize(int size) {
        if (size < 1) {
            return 20;
        }
        return Math.min(size, 100);
    }

    private Long resolveCustomerIdForUser(Long userId) {
        List<Long> ids = jdbc.queryForList(
                "SELECT customer_id FROM customers WHERE user_id = ? LIMIT 1",
                Long.class, userId
        );
        if (ids.isEmpty()) {
            throw BusinessException.notFound("Không tìm thấy hồ sơ khách hàng gắn với tài khoản này.");
        }
        return ids.get(0);
    }

    static OrderResponse toResponse(Order o) {
        List<OrderLineResponse> lines = o.getDetails().stream()
                .map(d -> new OrderLineResponse(
                        d.getOrderDetailId(),
                        d.getProductId(),
                        d.getOrderedQty(),
                        d.getDeliveredQty(),
                        d.getUnitPrice()
                ))
                .toList();
        return new OrderResponse(
                o.getOrderId(),
                o.getCustomerId(),
                o.getOrderSource().name(),
                o.getOrderStatus().name(),
                o.getPaymentStatus().name(),
                o.getOrderDate(),
                o.getExpectedReceiveDate(),
                o.getTotalAmount(),
                o.getNote(),
                o.getCreatedBy(),
                o.getConfirmedBy(),
                lines
        );
    }
}
