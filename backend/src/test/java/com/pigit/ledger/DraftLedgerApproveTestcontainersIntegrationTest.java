package com.pigit.ledger;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pigit.support.MysqlIntegrationTest;
import com.pigit.support.MysqlTestcontainers;
import com.pigit.support.TestAuthSupport;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@MysqlIntegrationTest
class DraftLedgerApproveTestcontainersIntegrationTest extends MysqlTestcontainers {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void seniorCreatesDraft_adminConfirm_insertsMainLedgersRow() throws Exception {
        Authentication seniorAuth = TestAuthSupport.authForPhone(jdbc, "0912345678");
        Authentication adminAuth = TestAuthSupport.authForPhone(jdbc, "0905214387");
        Long customerId = jdbc.queryForObject("SELECT customer_id FROM customers ORDER BY customer_id ASC LIMIT 1", Long.class);

        MvcResult created = mockMvc.perform(post("/api/drafts")
                        .with(authentication(seniorAuth))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "customerId", customerId,
                                "transactionType", "DEBT",
                                "amount", 4_200_000L,
                                "note", "TC draft approve"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.draftId").isNumber())
                .andReturn();

        Long draftId = objectMapper.readTree(created.getResponse().getContentAsString()).get("draftId").asLong();

        MvcResult confirmed = mockMvc.perform(post("/api/drafts/" + draftId + "/confirm")
                        .with(authentication(adminAuth)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ledgerId").isNumber())
                .andReturn();

        Long ledgerId = objectMapper.readTree(confirmed.getResponse().getContentAsString()).get("ledgerId").asLong();

        String draftStatus = jdbc.queryForObject(
                "SELECT status FROM draft_ledgers WHERE draft_id = ?", String.class, draftId);
        assertThat(draftStatus).isEqualTo("CONFIRMED");

        Map<String, Object> ledgerRow = jdbc.queryForMap(
                "SELECT transaction_type, source_type, amount, draft_id FROM main_ledgers WHERE ledger_id = ?", ledgerId);
        assertThat(ledgerRow.get("transaction_type")).isEqualTo("DEBT");
        assertThat(ledgerRow.get("source_type")).isEqualTo("DRAFT_APPROVED");
        assertThat(((Number) ledgerRow.get("amount")).longValue()).isEqualTo(4_200_000L);
        assertThat(((Number) ledgerRow.get("draft_id")).longValue()).isEqualTo(draftId);
    }
}