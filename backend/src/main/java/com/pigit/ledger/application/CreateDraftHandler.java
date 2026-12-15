package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.DraftAwaitingConfirmation;
import com.pigit.ledger.domain.DraftEntry;
import com.pigit.ledger.domain.TransactionType;
import com.pigit.ledger.infrastructure.DraftLedgerJpaRepository;
import com.pigit.shared.time.BusinessClock;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
public class CreateDraftHandler {

    private final DraftLedgerJpaRepository draftRepository;
    private final IdentityApi identityApi;
    private final BusinessClock clock;
    private final ApplicationEventPublisher events;

    public CreateDraftHandler(
            DraftLedgerJpaRepository draftRepository,
            IdentityApi identityApi,
            BusinessClock clock,
            ApplicationEventPublisher events
    ) {
        this.draftRepository = draftRepository;
        this.identityApi = identityApi;
        this.clock = clock;
        this.events = events;
    }

    @Transactional
    public Long handle(Long actorUserId, Long customerId, String transactionType, long amount, String note, String ip) {
        DraftEntry draft = DraftEntry.createPending(
                actorUserId,
                customerId,
                TransactionType.from(transactionType),
                amount,
                note,
                clock.today(),
                clock.now()
        );
        draft = draftRepository.saveAndFlush(draft);
        events.publishEvent(new DraftAwaitingConfirmation(
                draft.getDraftId(),
                customerId,
                draft.getTransactionType().name(),
                amount
        ));
        identityApi.audit(
                actorUserId,
                "CREATE_DRAFT",
                "draft_ledgers",
                draft.getDraftId(),
                null,
                Map.of("customerId", customerId, "transactionType", draft.getTransactionType().name(), "amount", amount),
                ip
        );
        return draft.getDraftId();
    }
}
