package com.pigit.ledger.application;

import com.pigit.identity.IdentityApi;
import com.pigit.ledger.infrastructure.DraftLedgerRepository;
import com.pigit.notification.NotificationApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class CreateDraftHandler {

    private final DraftLedgerRepository draftLedgerRepository;
    private final NotificationApi notificationApi;
    private final IdentityApi identityApi;

    public CreateDraftHandler(
            DraftLedgerRepository draftLedgerRepository,
            NotificationApi notificationApi,
            IdentityApi identityApi
    ) {
        this.draftLedgerRepository = draftLedgerRepository;
        this.notificationApi = notificationApi;
        this.identityApi = identityApi;
    }

    @Transactional
    public Long handle(Long actorUserId, Long customerId, String transactionType, long amount, String note, String ip) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Số tiền giao dịch phải lớn hơn 0.");
        }
        Long draftId = draftLedgerRepository.insertPending(
                actorUserId, customerId, transactionType.toUpperCase(), amount, note, LocalDate.now()
        );
        notificationApi.notifyAdmins("ORDER_AWAITING_CONFIRM", "Có phiếu nháp mới #DN-" + draftId + " chờ duyệt", "DRAFT", draftId);
        identityApi.audit(actorUserId, "CREATE_DRAFT", "draft_ledgers", draftId, ip);
        return draftId;
    }
}