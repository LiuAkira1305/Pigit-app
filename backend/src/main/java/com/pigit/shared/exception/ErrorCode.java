package com.pigit.shared.exception;

/**
 * Stable machine-readable error codes returned inside RFC 7807 ProblemDetail responses.
 */
public enum ErrorCode {
    VALIDATION_ERROR,
    BAD_REQUEST,
    UNAUTHORIZED,
    FORBIDDEN,
    NOT_FOUND,
    CONFLICT,
    ACCOUNT_LOCKED,
    MFA_REQUIRED,
    INVALID_MFA_CODE,
    INVALID_REFRESH_TOKEN,
    DRAFT_ALREADY_PROCESSED,
    LEDGER_IMMUTABLE,
    TRIP_LOCKED,
    INSUFFICIENT_STOCK,
    DUPLICATE_RESOURCE,
    SINGLE_ROLE_VIOLATION,
    DB_CONSTRAINT_VIOLATION,
    INTERNAL_ERROR
}
