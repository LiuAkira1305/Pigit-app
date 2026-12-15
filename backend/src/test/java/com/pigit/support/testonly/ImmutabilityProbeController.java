package com.pigit.support.testonly;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Test-only HTTP surface to exercise MySQL immutability triggers through {@link org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerAdapter}
 * and {@link com.pigit.shared.exception.GlobalExceptionHandler}. Not imported in production.
 */
@RestController
@RequestMapping("/api/__test/immutability")
public class ImmutabilityProbeController {

    private final JdbcTemplate jdbc;

    public ImmutabilityProbeController(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PostMapping("/main-ledgers/{ledgerId}/update-amount")
    @PreAuthorize("hasRole('ADMIN')")
    public void updateMainLedgerAmount(@PathVariable long ledgerId, @RequestParam long amount) {
        jdbc.update("UPDATE main_ledgers SET amount = ? WHERE ledger_id = ?", amount, ledgerId);
    }

    @DeleteMapping("/main-ledgers/{ledgerId}")
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteMainLedger(@PathVariable long ledgerId) {
        jdbc.update("DELETE FROM main_ledgers WHERE ledger_id = ?", ledgerId);
    }

    @PatchMapping("/trip-stops/{stopId}/force-status")
    @PreAuthorize("hasRole('ADMIN')")
    public void forceTripStopStatus(@PathVariable long stopId, @RequestParam String status) {
        jdbc.update("UPDATE trip_stops SET stop_status = ? WHERE stop_id = ?", status, stopId);
    }
}