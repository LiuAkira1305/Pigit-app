package com.pigit.shared.exception;

import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;
import java.sql.SQLException;
import java.time.Instant;
import java.util.Locale;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final String ERROR_TYPE_BASE = "https://pigit.vn/errors/";

    @ExceptionHandler(BusinessException.class)
    public ProblemDetail handleBusiness(BusinessException ex) {
        return buildProblem(ex.getStatus(), ex.getErrorCode(), ex.getMessage());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ProblemDetail handleBadRequest(IllegalArgumentException ex) {
        return buildProblem(HttpStatus.BAD_REQUEST, ErrorCode.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(IllegalStateException.class)
    public ProblemDetail handleConflict(IllegalStateException ex) {
        return buildProblem(HttpStatus.CONFLICT, ErrorCode.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(SecurityException.class)
    public ProblemDetail handleForbidden(SecurityException ex) {
        return buildProblem(HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN, ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return buildProblem(HttpStatus.FORBIDDEN, ErrorCode.FORBIDDEN, "Bạn không có quyền truy cập chức năng này.");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .findFirst()
                .orElse("Dữ liệu nhập chưa hợp lệ.");
        return buildProblem(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_ERROR, msg);
    }

    @ExceptionHandler(DataAccessException.class)
    public ProblemDetail handleDatabase(DataAccessException ex) {
        SQLException sqlEx = findSqlException(ex);
        String sqlState = sqlEx != null ? sqlEx.getSQLState() : null;
        int vendorCode = sqlEx != null ? sqlEx.getErrorCode() : -1;
        String root = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage();
        String lower = root != null ? root.toLowerCase(Locale.ROOT) : "";

        // MySQL trigger SIGNAL SQLSTATE '45000' -> HTTP 409 Conflict (Architecture 1.10)
        if ("45000".equals(sqlState)) {
            if (lower.contains("main_ledgers") || lower.contains("ledger_audit_logs") || lower.contains("append-only")) {
                return buildProblem(HttpStatus.CONFLICT, ErrorCode.LEDGER_IMMUTABLE,
                        "Sổ chính và nhật ký sổ là bất biến, không thể sửa hoặc xóa.");
            }
            if (lower.contains("draft_ledgers") || lower.contains("processed drafts")) {
                return buildProblem(HttpStatus.CONFLICT, ErrorCode.DRAFT_ALREADY_PROCESSED,
                        "Phiếu nháp đã được xử lý và khóa vĩnh viễn.");
            }
            if (lower.contains("trip is locked") || lower.contains("completed_locked") || lower.contains("trips:")) {
                return buildProblem(HttpStatus.CONFLICT, ErrorCode.TRIP_LOCKED,
                        "Chuyến hàng đã hoàn tất và bị khóa, không thể chỉnh sửa.");
            }
            return buildProblem(HttpStatus.CONFLICT, ErrorCode.CONFLICT,
                    root != null && !root.isBlank() ? root : "Thao tác bị từ chối bởi ràng buộc nghiệp vụ.");
        }

        // Duplicate key (MySQL 1062 / SQLSTATE 23000)
        if (vendorCode == 1062 || lower.contains("duplicate entry")) {
            if (lower.contains("uq_users_single_role")) {
                return buildProblem(HttpStatus.CONFLICT, ErrorCode.SINGLE_ROLE_VIOLATION,
                        "Hệ thống chỉ cho phép duy nhất 1 Admin và 1 Nhân viên cao cấp.");
            }
            return buildProblem(HttpStatus.CONFLICT, ErrorCode.DUPLICATE_RESOURCE,
                    "Dữ liệu bị trùng lặp (số điện thoại, mã phiếu hoặc bản ghi đã tồn tại).");
        }

        // Stock check constraint (chk_inv_qty)
        if (lower.contains("chk_inv_qty")) {
            return buildProblem(HttpStatus.CONFLICT, ErrorCode.INSUFFICIENT_STOCK,
                    "Số lượng tồn kho không đủ để xuất.");
        }

        // Fallback trigger/lock message matching when driver wraps SQLSTATE
        if (lower.contains("append-only")) {
            return buildProblem(HttpStatus.CONFLICT, ErrorCode.LEDGER_IMMUTABLE,
                    "Sổ chính và nhật ký sổ là bất biến, không thể sửa hoặc xóa.");
        }
        if (lower.contains("processed drafts")) {
            return buildProblem(HttpStatus.CONFLICT, ErrorCode.DRAFT_ALREADY_PROCESSED,
                    "Phiếu nháp đã được xử lý và khóa vĩnh viễn.");
        }
        if (lower.contains("trip is locked") || lower.contains("completed_locked")) {
            return buildProblem(HttpStatus.CONFLICT, ErrorCode.TRIP_LOCKED,
                    "Chuyến hàng đã hoàn tất và bị khóa, không thể chỉnh sửa.");
        }

        return buildProblem(HttpStatus.CONFLICT, ErrorCode.DB_CONSTRAINT_VIOLATION,
                "Không thể lưu dữ liệu do vi phạm ràng buộc hệ thống.");
    }

    private static SQLException findSqlException(Throwable ex) {
        Throwable cur = ex;
        while (cur != null) {
            if (cur instanceof SQLException sqlEx) {
                return sqlEx;
            }
            cur = cur.getCause();
        }
        return null;
    }

    private static ProblemDetail buildProblem(HttpStatus status, ErrorCode errorCode, String detail) {
        String safeDetail = (detail != null && !detail.isBlank()) ? detail : status.getReasonPhrase();
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, safeDetail);
        problem.setTitle(status.getReasonPhrase());
        problem.setType(URI.create(ERROR_TYPE_BASE + errorCode.name().toLowerCase(Locale.ROOT).replace('_', '-')));
        problem.setProperty("errorCode", errorCode.name());
        problem.setProperty("timestamp", Instant.now());
        // Compatibility alias for existing frontend api.js reading `data.error`
        problem.setProperty("error", safeDetail);
        return problem;
    }
}
