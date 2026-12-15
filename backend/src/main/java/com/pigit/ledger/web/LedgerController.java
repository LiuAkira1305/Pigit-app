package com.pigit.ledger.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.ledger.application.*;
import com.pigit.ledger.web.dto.LedgerDtos.*;
import com.pigit.shared.web.dto.MessageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Ledger", description = "Sổ cái, phiếu nháp và thanh toán nợ.")
@RestController
@RequestMapping("/api")
public class LedgerController {

    private final LedgerQueryService ledgerQueryService;
    private final AdjustLedgerHandler adjustLedgerHandler;
    private final CreateDraftHandler createDraftHandler;
    private final UpdateDraftHandler updateDraftHandler;
    private final DeleteDraftHandler deleteDraftHandler;
    private final ConfirmDraftHandler confirmDraftHandler;
    private final AdjustDraftHandler adjustDraftHandler;
    private final CancelDraftHandler cancelDraftHandler;
    private final RecordPaymentHandler recordPaymentHandler;
    private final RecordDirectDebtHandler recordDirectDebtHandler;

    public LedgerController(
            LedgerQueryService ledgerQueryService,
            AdjustLedgerHandler adjustLedgerHandler,
            CreateDraftHandler createDraftHandler,
            UpdateDraftHandler updateDraftHandler,
            DeleteDraftHandler deleteDraftHandler,
            ConfirmDraftHandler confirmDraftHandler,
            AdjustDraftHandler adjustDraftHandler,
            CancelDraftHandler cancelDraftHandler,
            RecordPaymentHandler recordPaymentHandler,
            RecordDirectDebtHandler recordDirectDebtHandler
    ) {
        this.ledgerQueryService = ledgerQueryService;
        this.adjustLedgerHandler = adjustLedgerHandler;
        this.createDraftHandler = createDraftHandler;
        this.updateDraftHandler = updateDraftHandler;
        this.deleteDraftHandler = deleteDraftHandler;
        this.confirmDraftHandler = confirmDraftHandler;
        this.adjustDraftHandler = adjustDraftHandler;
        this.cancelDraftHandler = cancelDraftHandler;
        this.recordPaymentHandler = recordPaymentHandler;
        this.recordDirectDebtHandler = recordDirectDebtHandler;
    }

    @GetMapping("/ledgers")
    @PreAuthorize("hasRole('ADMIN')")
    public LedgerListResponse listLedgers(
            @RequestParam(required = false) Long beforeId,
            @RequestParam(required = false) Integer limit
    ) {
        return ledgerQueryService.listLedgersWithSummary(beforeId, limit);
    }

    @GetMapping("/ledgers/audit-logs")
    @PreAuthorize("hasRole('ADMIN')")
    public List<LedgerAuditLogResponse> auditLogs() {
        return ledgerQueryService.auditLogs();
    }

    @PostMapping("/ledgers/adjust")
    @PreAuthorize("hasRole('ADMIN')")
    public LedgerIdMessageResponse adjustLedger(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody AdjustLedgerRequest body,
            HttpServletRequest request
    ) {
        String note = (body.note() != null && !body.note().isBlank())
                ? body.note().trim()
                : "Điều chỉnh bút toán sổ chính";
        Long newLedgerId = adjustLedgerHandler.handle(
                admin.userId(), body.ledgerId(), body.amount(), note, request.getRemoteAddr()
        );
        return new LedgerIdMessageResponse(newLedgerId, "Đã lập phiếu điều chỉnh thành công.");
    }

    @PostMapping("/ledgers/direct-debt")
    @PreAuthorize("hasRole('ADMIN')")
    public LedgerIdMessageResponse recordDirectDebt(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody DirectEntryRequest body,
            HttpServletRequest request
    ) {
        String note = (body.note() != null && !body.note().isBlank())
                ? body.note().trim()
                : "Admin ghi nợ trực tiếp vào Sổ chính";
        Long ledgerId = recordDirectDebtHandler.handle(
                admin.userId(), body.customerId(), body.amount(), note, request.getRemoteAddr()
        );
        return new LedgerIdMessageResponse(ledgerId, "Đã ghi nợ trực tiếp vào Sổ chính (#SC-" + ledgerId + ").");
    }

    @GetMapping("/drafts")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public List<DraftLedgerResponse> listDrafts() {
        return ledgerQueryService.listDrafts();
    }

    @PostMapping("/drafts")
    @PreAuthorize("hasRole('SENIOR_STAFF')")
    public DraftIdMessageResponse createDraft(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateDraftRequest body,
            HttpServletRequest request
    ) {
        Long draftId = createDraftHandler.handle(
                principal.userId(),
                body.customerId(),
                body.resolvedTransactionType(),
                body.amount(),
                body.note() != null ? body.note().trim() : "",
                request.getRemoteAddr()
        );
        return new DraftIdMessageResponse(draftId, "Đã lưu phiếu nháp #DN-" + draftId + " chờ duyệt!");
    }

    @PutMapping("/drafts/{id}")
    @PreAuthorize("hasRole('SENIOR_STAFF')")
    public DraftIdMessageResponse updateDraft(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateDraftRequest body,
            HttpServletRequest request
    ) {
        updateDraftHandler.handle(
                principal.userId(),
                id,
                body.customerId(),
                body.resolvedTransactionType(),
                body.amount(),
                body.note() != null ? body.note().trim() : "",
                request.getRemoteAddr()
        );
        return new DraftIdMessageResponse(id, "Đã cập nhật phiếu nháp #DN-" + id + " thành công.");
    }

    @DeleteMapping("/drafts/{id}")
    @PreAuthorize("hasRole('SENIOR_STAFF')")
    public DraftIdMessageResponse deleteDraft(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        deleteDraftHandler.handle(principal.userId(), id, request.getRemoteAddr());
        return new DraftIdMessageResponse(id, "Đã xóa phiếu nháp #DN-" + id + ".");
    }

    @PostMapping("/drafts/{id}/confirm")
    @PreAuthorize("hasRole('ADMIN')")
    public LedgerIdMessageResponse confirmDraft(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        Long ledgerId = confirmDraftHandler.handle(admin.userId(), id, request.getRemoteAddr());
        return new LedgerIdMessageResponse(ledgerId, "Đã duyệt phiếu #DN-" + id + " vào Sổ chính (#SC-" + ledgerId + ").");
    }

    @PostMapping("/drafts/{id}/adjust")
    @PreAuthorize("hasRole('ADMIN')")
    public LedgerIdMessageResponse adjustAndConfirmDraft(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @Valid @RequestBody AdjustDraftRequest body,
            HttpServletRequest request
    ) {
        String adjustNote = (body.note() != null && !body.note().isBlank())
                ? body.note().trim()
                : "Điều chỉnh số tiền trước khi chốt sổ";
        Long ledgerId = adjustDraftHandler.handle(
                admin.userId(), id, body.newAmount(), adjustNote, request.getRemoteAddr()
        );
        return new LedgerIdMessageResponse(ledgerId, "Đã chỉnh tiền và chốt vào Sổ chính (#SC-" + ledgerId + ").");
    }

    @Operation(summary = "Hủy phiếu nháp")
    @PostMapping("/drafts/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public MessageResponse cancelDraft(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CancelDraftRequest body,
            HttpServletRequest request
    ) {
        String reason = (body != null && body.reason() != null && !body.reason().isBlank())
                ? body.reason().trim()
                : "Hủy phiếu nháp";
        cancelDraftHandler.handle(admin.userId(), id, reason, request.getRemoteAddr());
        return new MessageResponse("Đã hủy phiếu nháp #DN-" + id + ".");
    }

    @GetMapping("/debt/summary")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public DebtFinanceResponse debtAndFinance() {
        return ledgerQueryService.debtAndFinance();
    }

    @PostMapping("/debt/settle")
    @PreAuthorize("hasRole('ADMIN')")
    public RecordPaymentResponse recordPayment(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody DirectEntryRequest body,
            HttpServletRequest request
    ) {
        String note = (body.note() != null && !body.note().isBlank())
                ? body.note().trim()
                : "Khách trả nợ tại cửa hàng";
        return recordPaymentHandler.handle(
                admin.userId(), body.customerId(), body.amount(), note, request.getRemoteAddr()
        );
    }
}