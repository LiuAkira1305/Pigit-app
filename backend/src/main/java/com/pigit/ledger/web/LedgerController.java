package com.pigit.ledger.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.ledger.application.*;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class LedgerController {

    private final LedgerQueryService ledgerQueryService;
    private final AdjustLedgerHandler adjustLedgerHandler;
    private final CreateDraftHandler createDraftHandler;
    private final ConfirmDraftHandler confirmDraftHandler;
    private final AdjustDraftHandler adjustDraftHandler;
    private final CancelDraftHandler cancelDraftHandler;
    private final RecordPaymentHandler recordPaymentHandler;

    public LedgerController(
            LedgerQueryService ledgerQueryService,
            AdjustLedgerHandler adjustLedgerHandler,
            CreateDraftHandler createDraftHandler,
            ConfirmDraftHandler confirmDraftHandler,
            AdjustDraftHandler adjustDraftHandler,
            CancelDraftHandler cancelDraftHandler,
            RecordPaymentHandler recordPaymentHandler
    ) {
        this.ledgerQueryService = ledgerQueryService;
        this.adjustLedgerHandler = adjustLedgerHandler;
        this.createDraftHandler = createDraftHandler;
        this.confirmDraftHandler = confirmDraftHandler;
        this.adjustDraftHandler = adjustDraftHandler;
        this.cancelDraftHandler = cancelDraftHandler;
        this.recordPaymentHandler = recordPaymentHandler;
    }

    @GetMapping("/ledgers")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public Map<String, Object> listLedgers() {
        return ledgerQueryService.listLedgersWithSummary();
    }

    @GetMapping("/ledgers/audit-logs")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public List<Map<String, Object>> auditLogs() {
        return ledgerQueryService.auditLogs();
    }

    @PostMapping("/ledgers/adjust")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> adjustLedger(
            @AuthenticationPrincipal UserPrincipal admin,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long targetLedgerId = ((Number) body.get("ledgerId")).longValue();
        long signedAmount = ((Number) body.get("amount")).longValue();
        String note = String.valueOf(body.getOrDefault("note", "Điều chỉnh bút toán sổ chính")).trim();
        Long newLedgerId = adjustLedgerHandler.handle(admin.userId(), targetLedgerId, signedAmount, note, request.getRemoteAddr());
        return Map.of("ledgerId", newLedgerId, "message", "Đã lập phiếu điều chỉnh thành công.");
    }

    @GetMapping("/drafts")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public List<Map<String, Object>> listDrafts() {
        return ledgerQueryService.listDrafts();
    }

    @PostMapping("/drafts")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    public Map<String, Object> createDraft(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long customerId = ((Number) body.get("customerId")).longValue();
        String txType = String.valueOf(body.getOrDefault("transactionType", "DEBT")).toUpperCase();
        long amount = ((Number) body.get("amount")).longValue();
        String note = String.valueOf(body.getOrDefault("note", "")).trim();
        Long draftId = createDraftHandler.handle(principal.userId(), customerId, txType, amount, note, request.getRemoteAddr());
        return Map.of("draftId", draftId, "message", "Đã lưu phiếu nháp #DN-" + draftId + " chờ duyệt!");
    }

    @PostMapping("/drafts/{id}/confirm")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> confirmDraft(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        Long ledgerId = confirmDraftHandler.handle(admin.userId(), id, request.getRemoteAddr());
        return Map.of("ledgerId", ledgerId, "message", "Đã duyệt phiếu #DN-" + id + " vào Sổ chính (#SC-" + ledgerId + ").");
    }

    @PostMapping("/drafts/{id}/adjust")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> adjustAndConfirmDraft(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        long newAmount = ((Number) body.get("newAmount")).longValue();
        String adjustNote = String.valueOf(body.getOrDefault("note", "Điều chỉnh số tiền trước khi chốt sổ")).trim();
        Long ledgerId = adjustDraftHandler.handle(admin.userId(), id, newAmount, adjustNote, request.getRemoteAddr());
        return Map.of("ledgerId", ledgerId, "message", "Đã chỉnh tiền và chốt vào Sổ chính (#SC-" + ledgerId + ").");
    }

    @PostMapping("/drafts/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> cancelDraft(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> body,
            HttpServletRequest request
    ) {
        String reason = body != null ? String.valueOf(body.getOrDefault("reason", "Hủy phiếu nháp")) : "Hủy phiếu nháp";
        cancelDraftHandler.handle(admin.userId(), id, reason, request.getRemoteAddr());
        return Map.of("message", "Đã hủy phiếu nháp #DN-" + id + ".");
    }

    @GetMapping("/debt/summary")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    public Map<String, Object> debtAndFinance() {
        return ledgerQueryService.debtAndFinance();
    }

    @PostMapping("/debt/settle")
    @PreAuthorize("hasRole('ADMIN')")
    public Map<String, Object> recordPayment(
            @AuthenticationPrincipal UserPrincipal admin,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request
    ) {
        Long customerId = ((Number) body.get("customerId")).longValue();
        long amount = ((Number) body.get("amount")).longValue();
        String note = String.valueOf(body.getOrDefault("note", "Khách trả nợ tại cửa hàng")).trim();
        Long ledgerId = recordPaymentHandler.handle(admin.userId(), customerId, amount, note, request.getRemoteAddr());
        return Map.of("ledgerId", ledgerId, "message", "Đã ghi nhận thu nợ thành công (#SC-" + ledgerId + ").");
    }
}