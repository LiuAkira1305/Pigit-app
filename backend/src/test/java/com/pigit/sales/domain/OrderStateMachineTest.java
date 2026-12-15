package com.pigit.sales.domain;

import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderStateMachineTest {

    private static final Instant NOW = Instant.parse("2026-12-13T01:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 13);

    @Test
    void appOrder_confirm_cancel_and_deliveryTransitions() {
        Order order = Order.createAppOrder(
                10L, PaymentStatus.DEBT, TODAY, TODAY.plusDays(2), "ghi chú",
                1L, List.of(new Order.LineSpec(100L, 5, 200_000L)), NOW
        );
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.AWAITING_CONFIRMATION);

        order.confirm(2L, NOW);
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PENDING);
        assertThat(order.getConfirmedBy()).isEqualTo(2L);

        order.markDelivering(NOW);
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.DELIVERING);

        order.markDeliveredFull(NOW);
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.DELIVERED);
        assertThat(order.getDetails().getFirst().getDeliveredQty()).isEqualTo(5);
    }

    @Test
    void cannotConfirmUnlessAwaiting() {
        Order order = Order.createPhoneOrder(
                10L, PaymentStatus.PAID, TODAY, null, null,
                1L, List.of(new Order.LineSpec(100L, 1, 50_000L)), NOW
        );
        assertThatThrownBy(() -> order.confirm(1L, NOW))
                .isInstanceOf(BusinessException.class)
                .extracting(ex -> ((BusinessException) ex).getErrorCode())
                .isEqualTo(ErrorCode.CONFLICT);
    }

    @Test
    void mismatchThenFinalize_updatesDeliveredQtyAndStatus() {
        Order order = Order.createPhoneOrder(
                10L, PaymentStatus.DEBT, TODAY, null, null,
                1L, List.of(
                        new Order.LineSpec(100L, 10, 100_000L),
                        new Order.LineSpec(200L, 4, 50_000L)
                ), NOW
        );
        order.markDelivering(NOW);
        order.markMismatch(Map.of(100L, 7, 200L, 4), "thiếu 3 bao", NOW);
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.MISMATCH_QTY);

        order.finalizeMismatchDelivery(NOW);
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.DELIVERED);
        assertThat(order.getTotalAmount()).isEqualTo(7 * 100_000L + 4 * 50_000L);
    }

    @Test
    void failedThenReopen_returnsToPending() {
        Order order = Order.createPhoneOrder(
                10L, PaymentStatus.DEBT, TODAY, null, null,
                1L, List.of(new Order.LineSpec(100L, 2, 80_000L)), NOW
        );
        order.markDelivering(NOW);
        order.markFailed(NOW);
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.FAILED);

        order.reopenForRedelivery(NOW);
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.PENDING);
    }

    @Test
    void cancelOnlyFromAwaitingOrPending() {
        Order order = Order.createAppOrder(
                10L, PaymentStatus.DEBT, TODAY, null, null,
                1L, List.of(new Order.LineSpec(100L, 1, 10_000L)), NOW
        );
        order.cancel("khách hủy", NOW);
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.CANCELLED);

        Order delivering = Order.createPhoneOrder(
                10L, PaymentStatus.DEBT, TODAY, null, null,
                1L, List.of(new Order.LineSpec(100L, 1, 10_000L)), NOW
        );
        delivering.markDelivering(NOW);
        assertThatThrownBy(() -> delivering.cancel("muộn", NOW))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void counterSale_startsDeliveredWithPhoneSource() {
        Order order = Order.createCounterSale(
                10L, PaymentStatus.PAID, TODAY, "tiền mặt",
                1L, List.of(new Order.LineSpec(100L, 3, 100_000L)), NOW
        );
        assertThat(order.getOrderStatus()).isEqualTo(OrderStatus.DELIVERED);
        assertThat(order.getOrderSource()).isEqualTo(OrderSource.PHONE);
        assertThat(order.getNote()).startsWith("Bán tại quầy");
        assertThat(order.getDetails().getFirst().getDeliveredQty()).isEqualTo(3);
    }
}
