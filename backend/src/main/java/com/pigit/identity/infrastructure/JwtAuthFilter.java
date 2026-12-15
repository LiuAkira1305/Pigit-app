package com.pigit.identity.infrastructure;

import com.pigit.identity.UserPrincipal;
import com.pigit.identity.domain.User;
import com.pigit.shared.time.BusinessClock;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

@Component
public class JwtAuthFilter extends OncePerRequestFilter {

    public static final String SSE_TICKET_COOKIE = "pigit_sse_ticket";

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final BusinessClock clock;

    public JwtAuthFilter(JwtService jwtService, UserRepository userRepository, BusinessClock clock) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.clock = clock;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        TokenCandidate candidate = extractToken(request);
        if (candidate != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                Claims claims = jwtService.parseClaims(candidate.value());
                boolean allowed = switch (candidate.kind()) {
                    case ACCESS -> jwtService.isAccessToken(claims);
                    case SSE_STREAM -> jwtService.isSseStreamTicket(claims) && isNotificationsStream(request);
                };
                if (allowed) {
                    Long userId = Long.valueOf(claims.getSubject());
                    Optional<User> found = userRepository.findById(userId);
                    if (found.isPresent()) {
                        User user = found.get();
                        if (user.isActive() && !user.isLockedAt(clock.now())) {
                            UserPrincipal principal = user.toPrincipal();
                            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                                    principal, null, principal.getAuthorities()
                            );
                            auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                            SecurityContextHolder.getContext().setAuthentication(auth);
                        }
                    }
                }
            } catch (JwtException | IllegalArgumentException ignored) {
                // Invalid or expired token -> stay unauthenticated
            }
        }
        filterChain.doFilter(request, response);
    }

    private TokenCandidate extractToken(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            return new TokenCandidate(header.substring(7).trim(), TokenKind.ACCESS);
        }
        // SSE EventSource cannot set Authorization — use short-lived HttpOnly cookie (never query JWT)
        if (isNotificationsStream(request) && request.getCookies() != null) {
            for (Cookie c : request.getCookies()) {
                if (SSE_TICKET_COOKIE.equals(c.getName()) && c.getValue() != null && !c.getValue().isBlank()) {
                    return new TokenCandidate(c.getValue().trim(), TokenKind.SSE_STREAM);
                }
            }
        }
        if (request.getCookies() != null) {
            for (Cookie c : request.getCookies()) {
                if ("pigit_token".equals(c.getName()) && c.getValue() != null && !c.getValue().isBlank()) {
                    return new TokenCandidate(c.getValue().trim(), TokenKind.ACCESS);
                }
            }
        }
        return null;
    }

    private static boolean isNotificationsStream(HttpServletRequest request) {
        String uri = request.getRequestURI();
        return uri != null && uri.contains("/api/notifications/stream");
    }

    private enum TokenKind {
        ACCESS,
        SSE_STREAM
    }

    private record TokenCandidate(String value, TokenKind kind) {
    }
}
