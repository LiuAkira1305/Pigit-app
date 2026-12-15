package com.pigit.shared.exception;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

import java.sql.SQLException;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void mapsSqlState45000MainLedgerTriggerTo409LedgerImmutable() {
        SQLException sqlEx = new SQLException("main_ledgers is append-only: UPDATE is not allowed", "45000", 1644);
        DataIntegrityViolationException ex = new DataIntegrityViolationException("trigger failed", sqlEx);

        ProblemDetail pd = handler.handleDatabase(ex);

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(pd.getProperties()).containsEntry("errorCode", ErrorCode.LEDGER_IMMUTABLE.name());
        assertThat(pd.getType().toString()).isEqualTo("https://pigit.vn/errors/ledger-immutable");
        assertThat(pd.getDetail()).isNotBlank();
    }

    @Test
    void mapsSqlState45000DraftTriggerTo409DraftAlreadyProcessed() {
        SQLException sqlEx = new SQLException("draft_ledgers: processed drafts are locked", "45000", 1644);
        DataIntegrityViolationException ex = new DataIntegrityViolationException("trigger failed", sqlEx);

        ProblemDetail pd = handler.handleDatabase(ex);

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(pd.getProperties()).containsEntry("errorCode", ErrorCode.DRAFT_ALREADY_PROCESSED.name());
    }

    @Test
    void mapsSqlState45000TripTriggerTo409TripLocked() {
        SQLException sqlEx = new SQLException("Trip is locked: cannot modify stops", "45000", 1644);
        DataIntegrityViolationException ex = new DataIntegrityViolationException("trigger failed", sqlEx);

        ProblemDetail pd = handler.handleDatabase(ex);

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(pd.getProperties()).containsEntry("errorCode", ErrorCode.TRIP_LOCKED.name());
    }

    @Test
    void mapsDuplicateSingleRoleConstraintToSingleRoleViolation() {
        SQLException sqlEx = new SQLException("Duplicate entry '1' for key 'users.uq_users_single_role'", "23000", 1062);
        DataIntegrityViolationException ex = new DataIntegrityViolationException("duplicate", sqlEx);

        ProblemDetail pd = handler.handleDatabase(ex);

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(pd.getProperties()).containsEntry("errorCode", ErrorCode.SINGLE_ROLE_VIOLATION.name());
    }

    @Test
    void mapsBusinessExceptionWithStableErrorCode() {
        BusinessException ex = BusinessException.conflict(ErrorCode.INSUFFICIENT_STOCK, "Tồn kho không đủ.");

        ProblemDetail pd = handler.handleBusiness(ex);

        assertThat(pd.getStatus()).isEqualTo(HttpStatus.CONFLICT.value());
        assertThat(pd.getProperties()).containsEntry("errorCode", ErrorCode.INSUFFICIENT_STOCK.name());
        assertThat(pd.getDetail()).isEqualTo("Tồn kho không đủ.");
    }
}
