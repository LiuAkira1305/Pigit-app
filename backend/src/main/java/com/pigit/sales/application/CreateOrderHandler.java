package com.pigit.sales.application;

import com.pigit.identity.IdentityApi;
import com.pigit.sales.domain.Order;
import com.pigit.sales.domain.PaymentStatus;
import com.pigit.sales.web.dto.SalesDtos.CreatePhoneOrderRequest;
import com.pigit.sales.web.dto.SalesDtos.OrderItemRequest;
import com.pigit.sales.infrastructure.OrderJpaRepository;
import com.pigit.shared.time.BusinessClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class CreateOrderHandler {

    private final OrderJpaRepository orderRepo;
    private final IdentityApi identityApi;
    private final BusinessClock clock;

    public CreateOrderHandler(OrderJpaRepository orderRepo, IdentityApi identityApi, BusinessClock clock) {
        this.orderRepo = orderRepo;
        this.identityApi = identityApi;
        this.clock = clock;
    }

    @Transactional
    public Long handle(Long actorUserId, CreatePhoneOrderRequest req, String ip) {
        String note = req.note() != null && !req.note().isBlank()
                ? req.note().trim()
                : "Đơn giao xe tải từ POS";
        PaymentStatus paymentStatus = req.paymentStatus() != null ? req.paymentStatus() : PaymentStatus.DEBT;

        List<Order.LineSpec> lines = new ArrayList<>();
        for (OrderItemRequest item : req.items()) {
            lines.add(new Order.LineSpec(item.productId(), item.qty(), item.unitPrice()));
        }

        Order order = Order.createPhoneOrder(
                req.customerId(),
                paymentStatus,
                clock.today(),
                req.expectedReceiveDate(),
                note,
                actorUserId,
                lines,
                clock.now()
        );
        Order saved = orderRepo.save(order);
        identityApi.audit(actorUserId, "CREATE_ORDER", "orders", saved.getOrderId(), ip);
        return saved.getOrderId();
    }
}
