package com.pigit.ledger.domain;

import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DraftEntryTest {

    private static final Instant NOW = Instant.parse("2026-12-11T10:00:00Z");
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 11);

    @Test
    void pendingDraftCanBeEditedAndDeletedOnlyByItsOwner() {
        DraftEntry draft = DraftEntry.createPending(2L, 10L, TransactionType.DEBT, 5_000_000L, "20 bao", TODAY, NOW);

        draft.editByOwner(2L, 11L, TransactionType.PAYMENT, 4_500_000L, "Sửa lại", NOW.plusSeconds(60));
        assertThat(draft.getCustomerId()).isEqualTo(11L);
        assertThat(draft.getTransactionType()).isEqualTo(TransactionType.PAYMENT);
        assertThat(draft.getAmount()).isEqualTo(4_500_000L);

        // Non-owner cannot edit or delete
        assertThatThrownBy(() -> draft.editByOwner(99L, 11L, TransactionType.DEBT, 1000L, "Hack", NOW))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.FORBIDDEN);

        assertThatThrownBy(() -> draft.ensureDeletableByOwner(99L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.FORBIDDEN);

        // Owner can delete while PENDING
        draft.ensureDeletableByOwner(2L);
    }

    @Test
    void confirmLocksDraftPermanently() {
        DraftEntry draft = DraftEntry.createPending(2L, 10L, TransactionType.DEBT, 5_000_000L, "Ghi nợ", TODAY, NOW);

        draft.confirm(1L, NOW);
        assertThat(draft.getStatus()).isEqualTo(DraftStatus.CONFIRMED);
        assertThat(draft.getProcessedBy()).isEqualTo(1L);
        assertThat(draft.getProcessedAt()).isEqualTo(NOW);

        // Any subsequent state transition or edit/delete must fail with DRAFT_ALREADY_PROCESSED
        assertThatThrownBy(() -> draft.confirm(1L, NOW))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.DRAFT_ALREADY_PROCESSED);

        assertThatThrownBy(() -> draft.adjust(1L, 4_000_000L, NOW))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.DRAFT_ALREADY_PROCESSED);

        assertThatThrownBy(() -> draft.cancel(1L, "Lý do", NOW))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.DRAFT_ALREADY_PROCESSED);

        assertThatThrownBy(() -> draft.editByOwner(2L, 10L, TransactionType.DEBT, 1_000_000L, "Sửa", NOW))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.DRAFT_ALREADY_PROCESSED);

        assertThatThrownBy(() -> draft.ensureDeletableByOwner(2L))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.DRAFT_ALREADY_PROCESSED);
    }

    @Test
    void adjustPreservesOriginalStaffAmount() {
        DraftEntry draft = DraftEntry.createPending(2L, 10L, TransactionType.DEBT, 5_000_000L, "Ghi nợ", TODAY, NOW);

        draft.adjust(1L, 4_800_000L, NOW);
        assertThat(draft.getStatus()).isEqualTo(DraftStatus.ADJUSTED);
        assertThat(draft.getAmount()).isEqualTo(5_000_000L);
        assertThat(draft.getProcessedBy()).isEqualTo(1L);
    }

    @Test
    void cancelRecordsReasonAndLocksDraft() {
        DraftEntry draft = DraftEntry.createPending(2L, 10L, TransactionType.DEBT, 5_000_000L, "Ghi nợ", TODAY, NOW);

        draft.cancel(1L, "Nhập nhầm khách", NOW);
        assertThat(draft.getStatus()).isEqualTo(DraftStatus.CANCELLED);
        assertThat(draft.getCancelReason()).isEqualTo("Nhập nhầm khách");
    }

    @Test
    void rejectsNonPositiveAmount() {
        assertThatThrownBy(() -> DraftEntry.createPending(2L, 10L, TransactionType.DEBT, 0L, "", TODAY, NOW))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
