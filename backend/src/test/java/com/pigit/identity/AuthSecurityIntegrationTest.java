package com.pigit.identity;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pigit.identity.infrastructure.AesGcmCryptoService;
import com.pigit.identity.infrastructure.TotpService;
import com.pigit.identity.infrastructure.UserRepository;
import com.pigit.shared.time.BusinessClock;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AesGcmCryptoService cryptoService;

    @Autowired
    private TotpService totpService;

    @Autowired
    private BusinessClock clock;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void adminLoginRequiresTotpAndIssuesRotatingRefreshToken() throws Exception {
        // 1. Admin password login must return MFA challenge, NOT an access token
        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", "0905214387",
                                "password", "admin123"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mfaRequired").value(true))
                .andExpect(jsonPath("$.token").doesNotExist())
                .andExpect(jsonPath("$.mfaToken").isNotEmpty())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginRes.getResponse().getContentAsString());
        String mfaToken = loginJson.get("mfaToken").asText();

        // 2. MFA challenge token MUST NOT be accepted as an access token
        mockMvc.perform(get("/api/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + mfaToken))
                .andExpect(status().isUnauthorized());

        // 3. Decrypt stored AES-GCM secret and compute valid TOTP code
        var admin = userRepository.findByPhoneOrEmailIgnoreCase("0905214387").orElseThrow();
        assertThat(admin.getMfaSecretEnc()).isNotEmpty();
        String secret = cryptoService.decrypt(admin.getMfaSecretEnc());
        String validOtp = totpService.generateCode(secret, clock.now());

        // 4. Verify TOTP -> returns 15-min access token + HttpOnly SameSite=Strict refresh cookie
        MvcResult verifyRes = mockMvc.perform(post("/api/auth/mfa/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "mfaToken", mfaToken,
                                "code", validOtp
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mfaRequired").value(false))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.expiresInSeconds").value(900))
                .andExpect(jsonPath("$.user.mfaEnabled").value(true))
                .andReturn();

        String setCookie1 = verifyRes.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie1)
                .contains("pigit_refresh_token=")
                .contains("HttpOnly")
                .contains("SameSite=Strict");
        String refreshToken1 = extractCookieValue(setCookie1, "pigit_refresh_token");

        // 5. Rotate refresh token -> succeeds and issues refreshToken2
        MvcResult refreshRes = mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie("pigit_refresh_token", refreshToken1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        String setCookie2 = refreshRes.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        String refreshToken2 = extractCookieValue(setCookie2, "pigit_refresh_token");
        assertThat(refreshToken2).isNotEqualTo(refreshToken1);

        // 6. Reuse of already-rotated refreshToken1 -> MUST fail 401 AND revoke family (invalidating refreshToken2!)
        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie("pigit_refresh_token", refreshToken1)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REFRESH_TOKEN"));

        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(new Cookie("pigit_refresh_token", refreshToken2)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("INVALID_REFRESH_TOKEN"));
    }

    @Test
    void enforcesSingleAdminAndSingleSeniorStaffAndWritesJsonAuditLogs() throws Exception {
        String adminAccessToken = authenticateAdmin();

        // Attempt to create a 2nd SENIOR_STAFF -> 409 SINGLE_ROLE_VIOLATION
        mockMvc.perform(post("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Duplicate Senior",
                                "phone", "0999000111",
                                "roleCode", "SENIOR_STAFF"
                        ))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.errorCode").value("SINGLE_ROLE_VIOLATION"));

        // Create a temporary FARM_STAFF user, update it, assign farms, and verify JSON old_values / new_values in audit_logs
        String testPhone = "0999" + (System.currentTimeMillis() % 1_000_000L);
        MvcResult created = mockMvc.perform(post("/api/users")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Nhân viên Test",
                                "phone", testPhone,
                                "email", "test-" + testPhone + "@pigit.vn",
                                "roleCode", "FARM_STAFF"
                        ))))
                .andExpect(status().isOk())
                .andReturn();

        Long userId = objectMapper.readTree(created.getResponse().getContentAsString()).get("userId").asLong();

        mockMvc.perform(put("/api/users/" + userId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Nhân viên Test Đã Sửa",
                                "phone", testPhone,
                                "email", "updated-" + testPhone + "@pigit.vn",
                                "roleCode", "FARM_STAFF",
                                "active", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Nhân viên Test Đã Sửa"));

        Long farmId = jdbc.queryForObject("SELECT farm_id FROM farms LIMIT 1", Long.class);
        mockMvc.perform(put("/api/users/" + userId + "/farms")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminAccessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("farmIds", List.of(farmId)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.farmIds[0]").value(farmId));

        Map<String, Object> updateAudit = jdbc.queryForMap("""
                SELECT old_values, new_values
                FROM audit_logs
                WHERE action = 'UPDATE_USER' AND record_id = ?
                ORDER BY audit_id DESC LIMIT 1
                """, userId);
        assertThat(String.valueOf(updateAudit.get("old_values"))).contains("Nhân viên Test");
        assertThat(String.valueOf(updateAudit.get("new_values"))).contains("Nhân viên Test Đã Sửa");

        // Cleanup temporary user & its audit/farm links
        jdbc.update("DELETE FROM employee_farms WHERE user_id = ?", userId);
        jdbc.update("DELETE FROM audit_logs WHERE record_id = ? AND table_name IN ('users', 'employee_farms')", userId);
        jdbc.update("DELETE FROM users WHERE user_id = ?", userId);
    }

    @Test
    void locksAccountAfterConfiguredFailedLoginAttempts() throws Exception {
        String phone = "0935112890"; // COMPANY_STAFF
        // Reset state first
        jdbc.update("UPDATE users SET failed_login_attempts = 0, locked_until = NULL WHERE phone = ?", phone);

        try {
            for (int i = 0; i < 5; i++) {
                mockMvc.perform(post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(Map.of(
                                        "identifier", phone,
                                        "password", "wrong-password"
                                ))))
                        .andExpect(status().isUnauthorized());
            }

            // 6th attempt must be 423 Locked with ACCOUNT_LOCKED
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(Map.of(
                                    "identifier", phone,
                                    "password", "123456"
                            ))))
                    .andExpect(status().isLocked())
                    .andExpect(jsonPath("$.errorCode").value("ACCOUNT_LOCKED"));
        } finally {
            jdbc.update("UPDATE users SET failed_login_attempts = 0, locked_until = NULL WHERE phone = ?", phone);
        }
    }

    private String authenticateAdmin() throws Exception {
        MvcResult loginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "identifier", "0905214387",
                                "password", "admin123"
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        String mfaToken = objectMapper.readTree(loginRes.getResponse().getContentAsString()).get("mfaToken").asText();
        var admin = userRepository.findByPhoneOrEmailIgnoreCase("0905214387").orElseThrow();
        String secret = cryptoService.decrypt(admin.getMfaSecretEnc());
        String otp = totpService.generateCode(secret, clock.now());

        MvcResult verifyRes = mockMvc.perform(post("/api/auth/mfa/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("mfaToken", mfaToken, "code", otp))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(verifyRes.getResponse().getContentAsString()).get("token").asText();
    }

    private static String extractCookieValue(String setCookieHeader, String name) {
        String prefix = name + "=";
        int start = setCookieHeader.indexOf(prefix);
        assertThat(start).isGreaterThanOrEqualTo(0);
        int valueStart = start + prefix.length();
        int end = setCookieHeader.indexOf(';', valueStart);
        return end > 0 ? setCookieHeader.substring(valueStart, end) : setCookieHeader.substring(valueStart);
    }
}
