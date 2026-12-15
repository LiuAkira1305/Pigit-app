package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.domain.DraftEntry;
import com.pigit.ledger.domain.TransactionType;
import com.pigit.ledger.infrastructure.DraftLedgerJpaRepository;
import com.pigit.shared.exception.BusinessException;
import com.pigit.shared.exception.ErrorCode;
import com.pigit.shared.time.BusinessClock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class UpdateDraftHandler {

    private final DraftLedgerJpaRepository draftRepository;
    private final IdentityApi identityApi;
    private final BusinessClock clock;

    public UpdateDraftHandler(
            DraftLedgerJpaRepository draftRepository,
            IdentityApi identityApi,
            BusinessClock clock
    ) {
        this.draftRepository = draftRepository;
        this.identityApi = identityApi;
        this.clock = clock;
    }

    @Transactional
    public void handle(
            Long actorUserId,
            long draftId,
            Long customerId,
            String transactionType,
            long amount,
            String note,
            String ip
    ) {
        DraftEntry draft = draftRepository.findByIdForUpdate(draftId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy phiếu nháp #" + draftId));
        if (draft.isCounterSale()) {
            throw BusinessException.conflict(ErrorCode.CONFLICT,
                    "Không thể sửa phiếu bán tại quầy trên form nháp thường. Hủy và tạo lại nếu cần.");
        }

        Map<String, Object> oldValues = Map.of(
                "customerId", draft.getCustomerId(),
                "transactionType", draft.getTransactionType().name(),
                "amount", draft.getAmount(),
                "note", draft.getNote() != null ? draft.getNote() : ""
        );

        draft.editByOwner(actorUserId, customerId, TransactionType.from(transactionType), amount, note, clock.now());
        draftRepository.save(draft);

        identityApi.audit(
                actorUserId,
                "UPDATE_DRAFT",
                "draft_ledgers",
                draftId,
                oldValues,
                Map.of(
                        "customerId", draft.getCustomerId(),
                        "transactionType", draft.getTransactionType().name(),
                        "amount", draft.getAmount(),
                        "note", draft.getNote() != null ? draft.getNote() : ""
                ),
                ip
        );
    }
}
