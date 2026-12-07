package com.pigit.identity.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.identity.application.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return authService.health();
    }

    @PostMapping("/auth/login")
    public ResponseEntity<Map<String, Object>> login(
            @RequestBody Map<String, String> body,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        return authService.login(body, request, response);
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Map<String, Object>> logout(HttpServletResponse response) {
        return ResponseEntity.ok(authService.logout(response));
    }

    @GetMapping("/auth/me")
    public Map<String, Object> me(@AuthenticationPrincipal UserPrincipal principal) {
        return authService.me(principal);
    }

    @PutMapping("/auth/profile")
    public Map<String, Object> updateProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, String> body
    ) {
        return authService.updateProfile(principal, body);
    }

    @PutMapping("/auth/password")
    public Map<String, Object> changePassword(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, String> body,
            HttpServletRequest request
    ) {
        return authService.changePassword(principal, body, request);
    }
}