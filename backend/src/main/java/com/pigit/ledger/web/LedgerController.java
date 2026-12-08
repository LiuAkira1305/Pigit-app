package com.pigit.ledger.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.ledger.application.AdjustDraftHandler;
import com.pigit.ledger.application.AdjustLedgerHandler;
import com.pigit.ledger.application.CancelDraftHandler;
import com.pigit.ledger.application.ConfirmDraftHandler;
import com.pigit.ledger.application.CreateDraftHandler;
import com.pigit.ledger.application.LedgerQueryService;
import com.pigit.ledger.application.RecordPaymentHandler;
import com.pigit.ledger.web.dto.request.AdjustDraftRequest;
import com.pigit.ledger.web.dto.request.AdjustLedgerRequest;
import com.pigit.ledger.web.dto.request.CancelDraftRequest;
import com.pigit.ledger.web.dto.request.CreateDraftRequest;
import com.pigit.ledger.web.dto.request.RecordPaymentRequest;
import com.pigit.ledger.web.dto.response.CreateDraftResponse;
import com.pigit.ledger.web.dto.response.DebtSummaryResponse;
import com.pigit.ledger.web.dto.response.DraftCancelResponse;
import com.pigit.ledger.web.dto.response.DraftLedgerItemResponse;
import com.pigit.ledger.web.dto.response.LedgerActionResponse;
import com.pigit.ledger.web.dto.response.LedgerAuditLogResponse;
import com.pigit.ledger.web.dto.response.LedgerOverviewResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Ledger", description = "Quản lý Sổ chính công nợ (append-only), Sổ nháp chờ duyệt, thu nợ và nhật ký kiểm toán")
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
    @Operation(
            summary = "Lấy tổng quan Sổ chính và danh sách bút toán",
            description = "Trả về số liệu tổng hợp công nợ và tối đa 200 bút toán Sổ chính gần nhất."
    )
    public LedgerOverviewResponse listLedgers() {
        return ledgerQueryService.listLedgersWithSummary();
    }

    @GetMapping("/ledgers/audit-logs")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    @Operation(
            summary = "Xem nhật ký kiểm toán Sổ nháp và Sổ chính",
            description = "Trả về 50 bản ghi kiểm toán gần nhất về duyệt, điều chỉnh, hủy phiếu nháp và điều chỉnh Sổ chính."
    )
    public List<LedgerAuditLogResponse> auditLogs() {
        return ledgerQueryService.auditLogs();
    }

    @PostMapping("/ledgers/adjust")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Lập bút toán điều chỉnh trên Sổ chính",
            description = "Ghi nhận một bút toán bù trừ (append-only) tham chiếu tới bút toán Sổ chính gốc."
    )
    public LedgerActionResponse adjustLedger(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody AdjustLedgerRequest body,
            HttpServletRequest request
    ) {
        String note = body.note() != null && !body.note().isBlank()
                ? body.note().trim()
                : "Điều chỉnh bút toán sổ chính";
        Long newLedgerId = adjustLedgerHandler.handle(
                admin.userId(),
                body.ledgerId(),
                body.amount(),
                note,
                request.getRemoteAddr()
        );
        return new LedgerActionResponse(newLedgerId, "Đã lập phiếu điều chỉnh thành công.");
    }

    @GetMapping("/drafts")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    @Operation(
            summary = "Lấy danh sách phiếu nháp công nợ",
            description = "Trả về tất cả phiếu nháp sắp xếp theo trạng thái PENDING trước, kèm công nợ hiện tại và hạn mức khách hàng."
    )
    public List<DraftLedgerItemResponse> listDrafts() {
        return ledgerQueryService.listDrafts();
    }

    @PostMapping("/drafts")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF','COMPANY_STAFF')")
    @Operation(
            summary = "Tạo phiếu nháp giao dịch công nợ mới",
            description = "Tạo phiếu nháp ở trạng thái PENDING và gửi thông báo cho Admin chờ duyệt."
    )
    public CreateDraftResponse createDraft(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateDraftRequest body,
            HttpServletRequest request
    ) {
        String txType = body.transactionType() != null && !body.transactionType().isBlank()
                ? body.transactionType().trim().toUpperCase()
                : "DEBT";
        String note = body.note() != null ? body.note().trim() : "";
        Long draftId = createDraftHandler.handle(
                principal.userId(),
                body.customerId(),
                txType,
                body.amount(),
                note,
                request.getRemoteAddr()
        );
        return new CreateDraftResponse(draftId, "Đã lưu phiếu nháp #DN-" + draftId + " chờ duyệt!");
    }

    @PostMapping("/drafts/{id}/confirm")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Duyệt phiếu nháp vào Sổ chính",
            description = "Chốt phiếu nháp PENDING sang trạng thái CONFIRMED và ghi nhận bút toán tương ứng vào Sổ chính."
    )
    public LedgerActionResponse confirmDraft(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        Long ledgerId = confirmDraftHandler.handle(admin.userId(), id, request.getRemoteAddr());
        return new LedgerActionResponse(ledgerId, "Đã duyệt phiếu #DN-" + id + " vào Sổ chính (#SC-" + ledgerId + ").");
    }

    @PostMapping("/drafts/{id}/adjust")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Điều chỉnh số tiền và chốt phiếu nháp vào Sổ chính",
            description = "Cập nhật phiếu nháp sang trạng thái ADJUSTED với số tiền mới và ghi bút toán vào Sổ chính."
    )
    public LedgerActionResponse adjustAndConfirmDraft(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @Valid @RequestBody AdjustDraftRequest body,
            HttpServletRequest request
    ) {
        String adjustNote = body.note() != null && !body.note().isBlank()
                ? body.note().trim()
                : "Điều chỉnh số tiền trước khi chốt sổ";
        Long ledgerId = adjustDraftHandler.handle(admin.userId(), id, body.newAmount(), adjustNote, request.getRemoteAddr());
        return new LedgerActionResponse(ledgerId, "Đã chỉnh tiền và chốt vào Sổ chính (#SC-" + ledgerId + ").");
    }

    @PostMapping("/drafts/{id}/cancel")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Hủy phiếu nháp",
            description = "Chuyển phiếu nháp PENDING sang trạng thái CANCELLED và ghi nhật ký kiểm toán."
    )
    public DraftCancelResponse cancelDraft(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CancelDraftRequest body,
            HttpServletRequest request
    ) {
        String reason = body != null && body.reason() != null && !body.reason().isBlank()
                ? body.reason().trim()
                : "Hủy phiếu nháp";
        cancelDraftHandler.handle(admin.userId(), id, reason, request.getRemoteAddr());
        return new DraftCancelResponse("Đã hủy phiếu nháp #DN-" + id + ".");
    }

    @GetMapping("/debt/summary")
    @PreAuthorize("hasAnyRole('ADMIN','SENIOR_STAFF')")
    @Operation(
            summary = "Lấy báo cáo tuổi nợ và lợi nhuận trang trại",
            description = "Tổng hợp tuổi nợ khách hàng và lợi nhuận trang trại từ module Reporting."
    )
    public DebtSummaryResponse debtAndFinance() {
        return ledgerQueryService.debtAndFinance();
    }

    @PostMapping("/debt/settle")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(
            summary = "Ghi nhận thu nợ trực tiếp từ khách hàng",
            description = "Ghi trực tiếp một bút toán PAYMENT vào Sổ chính cho khách hàng."
    )
    public LedgerActionResponse recordPayment(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody RecordPaymentRequest body,
            HttpServletRequest request
    ) {
        String note = body.note() != null && !body.note().isBlank()
                ? body.note().trim()
                : "Khách trả nợ tại cửa hàng";
        Long ledgerId = recordPaymentHandler.handle(
                admin.userId(),
                body.customerId(),
                body.amount(),
                note,
                request.getRemoteAddr()
        );
        return new LedgerActionResponse(ledgerId, "Đã ghi nhận thu nợ thành công (#SC-" + ledgerId + ").");
    }
}
