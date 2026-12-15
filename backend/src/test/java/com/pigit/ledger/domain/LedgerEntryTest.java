package com.pigit.ledger.domain;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LedgerEntryTest {

    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 11);

    @Test
    void ledgerEntryHasNoPublicSetters() {
        boolean hasSetter = Arrays.stream(LedgerEntry.class.getMethods())
                .map(Method::getName)
                .anyMatch(name -> name.startsWith("set"));
        assertThat(hasSetter).isFalse();
    }

    @Test
    void verifiesAllFiveSourceFactories() {
        LedgerEntry draftApproved = LedgerEntry.fromDraftApproved(
                10L, TransactionType.DEBT, 1_000_000L, 55L, "Duyệt nháp", 1L, TODAY, NOW);
        assertThat(draftApproved.getSourceType()).isEqualTo(LedgerSourceType.DRAFT_APPROVED);
        assertThat(draftApproved.getDraftId()).isEqualTo(55L);
        assertThat(draftApproved.getOrderId()).isNull();
        assertThat(draftApproved.getAdjustsLedgerId()).isNull();
        assertThat(draftApproved.getCreatedBy()).isEqualTo(1L);

        LedgerEntry deliverySuccess = LedgerEntry.fromDeliverySuccess(
                10L, 77L, 2_000_000L, "Giao đủ", TODAY, NOW);
        assertThat(deliverySuccess.getSourceType()).isEqualTo(LedgerSourceType.DELIVERY_SUCCESS);
        assertThat(deliverySuccess.getTransactionType()).isEqualTo(TransactionType.DEBT);
        assertThat(deliverySuccess.getOrderId()).isEqualTo(77L);
        assertThat(deliverySuccess.getCreatedBy()).isNull();

        LedgerEntry mismatchManual = LedgerEntry.fromDeliveryMismatchManual(
                10L, 78L, 1_800_000L, "Chốt lệch", 1L, TODAY, NOW);
        assertThat(mismatchManual.getSourceType()).isEqualTo(LedgerSourceType.DELIVERY_MISMATCH_MANUAL);
        assertThat(mismatchManual.getTransactionType()).isEqualTo(TransactionType.DEBT);
        assertThat(mismatchManual.getOrderId()).isEqualTo(78L);
        assertThat(mismatchManual.getCreatedBy()).isEqualTo(1L);

        LedgerEntry adminDirect = LedgerEntry.fromAdminDirect(
                10L, TransactionType.PAYMENT, 500_000L, "Thu nợ", 1L, TODAY, NOW);
        assertThat(adminDirect.getSourceType()).isEqualTo(LedgerSourceType.ADMIN_DIRECT);
        assertThat(adminDirect.getDraftId()).isNull();
        assertThat(adminDirect.getOrderId()).isNull();
        assertThat(adminDirect.getAdjustsLedgerId()).isNull();
        assertThat(adminDirect.getCreatedBy()).isEqualTo(1L);

        LedgerEntry adminAdjust = LedgerEntry.fromAdminAdjustment(
                10L, TransactionType.PAYMENT, 200_000L, 99L, "Điều chỉnh", 1L, TODAY, NOW);
        assertThat(adminAdjust.getSourceType()).isEqualTo(LedgerSourceType.ADMIN_ADJUSTMENT);
        assertThat(adminAdjust.getAdjustsLedgerId()).isEqualTo(99L);
        assertThat(adminAdjust.getCreatedBy()).isEqualTo(1L);
    }

    @Test
    void enforcesFactoryInvariants() {
        assertThatThrownBy(() -> LedgerEntry.fromDraftApproved(10L, TransactionType.DEBT, 0L, 1L, "", 1L, TODAY, NOW))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> LedgerEntry.fromDraftApproved(10L, TransactionType.DEBT, 100L, null, "", 1L, TODAY, NOW))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> LedgerEntry.fromDeliverySuccess(10L, null, 100L, "", TODAY, NOW))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> LedgerEntry.fromAdminAdjustment(10L, TransactionType.DEBT, 100L, null, "", 1L, TODAY, NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
