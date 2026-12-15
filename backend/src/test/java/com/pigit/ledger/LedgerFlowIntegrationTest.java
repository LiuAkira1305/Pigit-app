package com.pigit.ledger;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pigit.identity.UserPrincipal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class LedgerFlowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void seniorStaffCanCreateEditDeleteOwnPendingDraftAndAdminCannotCreateDraft() throws Exception {
        Authentication seniorAuth = authForPhone("0912345678");
        Authentication adminAuth = authForPhone("0905214387");
        Long customerId = jdbc.queryForObject("SELECT customer_id FROM customers LIMIT 1", Long.class);

        // Admin cannot create drafts (tightened to SENIOR_STAFF only)
        mockMvc.perform(post("/api/drafts")
                        .with(authentication(adminAuth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "customerId", customerId,
                                "transactionType", "DEBT",
                                "amount", 1_000_000L,
                                "note", "Admin thử tạo nháp"
                        ))))
                .andExpect(status().isForbidden());

        // SENIOR_STAFF creates a PENDING draft
        MvcResult created = mockMvc.perform(post("/api/drafts")
                        .with(authentication(seniorAuth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "customerId", customerId,
                                "transactionType", "DEBT",
                                "amount", 2_500_000L,
                                "note", "Phiếu nháp test"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        Long draftId = objectMapper.readTree(created.getResponse().getContentAsString()).get("draftId").asLong();

        // SENIOR_STAFF edits their own PENDING draft
        mockMvc.perform(put("/api/drafts/" + draftId)
                        .with(authentication(seniorAuth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "customerId", customerId,
                                "transactionType", "DEBT",
                                "amount", 3_000_000L,
                                "note", "Phiếu nháp test đã sửa"
                        ))))
                .andExpect(status().isOk());

        Long updatedAmount = jdbc.queryForObject("SELECT amount FROM draft_ledgers WHERE draft_id = ?", Long.class, draftId);
        assertThat(updatedAmount).isEqualTo(3_000_000L);

        // SENIOR_STAFF deletes their own PENDING draft
        mockMvc.perform(delete("/api/drafts/" + draftId)
                        .with(authentication(seniorAuth)))
                .andExpect(status().isOk());

        Integer count = jdbc.queryForObject("SELECT COUNT(*) FROM draft_ledgers WHERE draft_id = ?", Integer.class, draftId);
        assertThat(count).isZero();
    }

    @Test
    void adminDirectDebtAndCursorBasedPaginationWorkCorrectly() throws Exception {
        Authentication adminAuth = authForPhone("0905214387");
        Long customerId = jdbc.queryForObject("SELECT customer_id FROM customers LIMIT 1", Long.class);

        // Admin records direct debt (ADMIN_DIRECT, DEBT)
        MvcResult directDebtRes = mockMvc.perform(post("/api/ledgers/direct-debt")
                        .with(authentication(adminAuth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "customerId", customerId,
                                "amount", 1_234_000L,
                                "note", "Admin ghi nợ trực tiếp test"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ledgerId").isNumber())
                .andReturn();
        Long newLedgerId = objectMapper.readTree(directDebtRes.getResponse().getContentAsString()).get("ledgerId").asLong();

        Map<String, Object> row = jdbc.queryForMap(
                "SELECT transaction_type, source_type, amount FROM main_ledgers WHERE ledger_id = ?", newLedgerId);
        assertThat(row.get("transaction_type")).isEqualTo("DEBT");
        assertThat(row.get("source_type")).isEqualTo("ADMIN_DIRECT");
        assertThat(((Number) row.get("amount")).longValue()).isEqualTo(1_234_000L);

        // Cursor-based pagination: page 1 with limit=2
        MvcResult page1Res = mockMvc.perform(get("/api/ledgers?limit=2")
                        .with(authentication(adminAuth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(2))
                .andExpect(jsonPath("$.hasMore").value(true))
                .andExpect(jsonPath("$.nextCursor").isNumber())
                .andExpect(jsonPath("$.entries[0].transactionDualDate.lunar").isNotEmpty())
                .andReturn();

        JsonNode p1 = objectMapper.readTree(page1Res.getResponse().getContentAsString());
        long page1LastId = p1.get("nextCursor").asLong();
        assertThat(p1.get("entries").get(0).get("ledgerId").asLong()).isGreaterThan(page1LastId);

        // Page 2 with beforeId=page1LastId
        MvcResult page2Res = mockMvc.perform(get("/api/ledgers?limit=2&beforeId=" + page1LastId)
                        .with(authentication(adminAuth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.entries.length()").value(2))
                .andReturn();

        JsonNode p2 = objectMapper.readTree(page2Res.getResponse().getContentAsString());
        assertThat(p2.get("entries").get(0).get("ledgerId").asLong()).isLessThan(page1LastId);
    }

    private Authentication authForPhone(String phone) {
        Map<String, Object> row = jdbc.queryForMap("""
                SELECT u.user_id, u.phone, u.full_name, r.role_code, r.role_name, u.is_active
                FROM users u JOIN roles r ON r.role_id = u.role_id
                WHERE u.phone = ?
                """, phone);
        UserPrincipal principal = new UserPrincipal(
                ((Number) row.get("user_id")).longValue(),
                (String) row.get("phone"),
                (String) row.get("full_name"),
                (String) row.get("role_code"),
                (String) row.get("role_name"),
                Boolean.TRUE.equals(row.get("is_active"))
        );
        return new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities());
    }
}
