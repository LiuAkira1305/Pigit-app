package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.domain.DraftEntry;
import com.pigit.ledger.infrastructure.DraftLedgerJpaRepository;
import com.pigit.shared.exception.BusinessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class DeleteDraftHandler {

    private final DraftLedgerJpaRepository draftRepository;
    private final IdentityApi identityApi;

    public DeleteDraftHandler(DraftLedgerJpaRepository draftRepository, IdentityApi identityApi) {
        this.draftRepository = draftRepository;
        this.identityApi = identityApi;
    }

    @Transactional
    public void handle(Long actorUserId, long draftId, String ip) {
        DraftEntry draft = draftRepository.findByIdForUpdate(draftId)
                .orElseThrow(() -> BusinessException.notFound("Không tìm thấy phiếu nháp #" + draftId));

        draft.ensureDeletableByOwner(actorUserId);

        Map<String, Object> oldValues = Map.of(
                "customerId", draft.getCustomerId(),
                "transactionType", draft.getTransactionType().name(),
                "amount", draft.getAmount()
        );

        draftRepository.delete(draft);
        identityApi.audit(actorUserId, "DELETE_DRAFT", "draft_ledgers", draftId, oldValues, null, ip);
    }
}
