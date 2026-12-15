package com.pigit.sales.application;

import com.pigit.sales.application.CounterSaleExecutor.Line;
import com.pigit.sales.web.dto.SalesDtos.CounterSaleRequest;
import com.pigit.sales.web.dto.SalesDtos.CounterSaleResponse;
import com.pigit.sales.web.dto.SalesDtos.OrderItemRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class CounterSaleHandler {

    private final CounterSaleExecutor executor;

    public CounterSaleHandler(CounterSaleExecutor executor) {
        this.executor = executor;
    }

    @Transactional
    public CounterSaleResponse handle(Long actorUserId, CounterSaleRequest req, String ip) {
        long cashAmount = req.cashAmount() != null ? req.cashAmount() : 0L;
        List<Line> lines = new ArrayList<>();
        if (req.items() != null) {
            for (OrderItemRequest item : req.items()) {
                lines.add(new Line(item.productId(), item.qty(), item.unitPrice()));
            }
        }
        return executor.apply(
                actorUserId,
                req.customerId(),
                cashAmount,
                req.note(),
                lines,
                "COUNTER_SALE",
                ip
        );
    }
}
