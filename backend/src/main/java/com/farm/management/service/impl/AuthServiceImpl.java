package com.farm.management.service.impl;

import com.farm.management.dto.request.LoginRequest;
import com.farm.management.dto.request.RefreshTokenRequest;
import com.farm.management.dto.request.RegisterRequest;
import com.farm.management.dto.response.AuthResponse;
import com.farm.management.entity.Role;
import com.farm.management.entity.User;
import com.farm.management.exception.BadRequestException;
import com.farm.management.exception.ResourceNotFoundException;
import com.farm.management.repository.RoleRepository;
import com.farm.management.repository.UserRepository;
import com.farm.management.security.CustomUserDetails;
import com.farm.management.security.JwtTokenProvider;
import com.farm.management.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider tokenProvider;

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String phone = Objects.requireNonNull(request.getPhone(), "Số điện thoại không được để trống");
        String password = Objects.requireNonNull(request.getPassword(), "Mật khẩu không được để trống");

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(phone, password)
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);

        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        String accessToken = tokenProvider.generateToken(authentication);
        String refreshToken = tokenProvider.generateRefreshToken(userDetails.getUsername());

        Long userId = userDetails.getUserId();
        if (userId != null) {
            userRepository.findById(userId).ifPresent(user -> {
                user.setLastLoginAt(LocalDateTime.now());
                user.setFailedLoginAttempts(0);
                userRepository.save(user);
            });
        }

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .userId(userId)
                .fullName(userDetails.getFullName())
                .phone(userDetails.getPhone())
                .role(userDetails.getRoleCode())
                .build();
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String phone = Objects.requireNonNull(request.getPhone(), "Số điện thoại không được để trống");
        String password = Objects.requireNonNull(request.getPassword(), "Mật khẩu không được để trống");
        String fullName = Objects.requireNonNull(request.getFullName(), "Họ và tên không được để trống");

        if (userRepository.existsByPhone(phone)) {
            throw new BadRequestException("Số điện thoại này đã được đăng ký tài khoản!");
        }

        String targetRoleCode = (request.getRoleCode() != null && !request.getRoleCode().isBlank())
                ? request.getRoleCode()
                : "CUSTOMER";

        Role role = roleRepository.findByRoleCode(targetRoleCode)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy vai trò: " + targetRoleCode));

        User user = User.builder()
                .fullName(fullName)
                .phone(phone)
                .passwordHash(passwordEncoder.encode(password))
                .role(role)
                .isActive(true)
                .failedLoginAttempts(0)
                .mfaEnabled(false)
                .build();

        User savedUser = userRepository.save(user);

        Map<String, Object> claims = new HashMap<>();
        Long savedUserId = savedUser.getUserId();
        claims.put("userId", savedUserId != null ? savedUserId : 0L);
        claims.put("fullName", savedUser.getFullName());
        claims.put("role", role.getRoleCode());

        String accessToken = tokenProvider.generateToken(phone, claims);
        String refreshToken = tokenProvider.generateRefreshToken(phone);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .userId(savedUserId)
                .fullName(savedUser.getFullName())
                .phone(savedUser.getPhone())
                .role(role.getRoleCode())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String token = Objects.requireNonNull(request.getRefreshToken(), "Refresh token không được để trống");
        if (!tokenProvider.validateToken(token)) {
            throw new BadRequestException("Refresh token không hợp lệ hoặc đã hết hạn!");
        }

        String phone = tokenProvider.getUsernameFromJwt(token);
        if (phone == null || phone.isBlank()) {
            throw new BadRequestException("Không thể xác thực số điện thoại từ token");
        }

        User user = userRepository.findByPhone(phone)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng không tồn tại"));

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new BadRequestException("Tài khoản người dùng đã bị vô hiệu hóa");
        }

        String roleCode = user.getRole() != null ? user.getRole().getRoleCode() : "CUSTOMER";
        Long userId = user.getUserId();

        Map<String, Object> claims = new HashMap<>();
        claims.put("userId", userId != null ? userId : 0L);
        claims.put("fullName", user.getFullName());
        claims.put("role", roleCode);

        String newAccessToken = tokenProvider.generateToken(phone, claims);
        String newRefreshToken = tokenProvider.generateRefreshToken(phone);

        return AuthResponse.builder()
                .accessToken(newAccessToken)
                .refreshToken(newRefreshToken)
                .tokenType("Bearer")
                .userId(userId)
                .fullName(user.getFullName())
                .phone(phone)
                .role(roleCode)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated() || "anonymousUser".equals(authentication.getPrincipal())) {
            throw new BadRequestException("Chưa đăng nhập hoặc phiên làm việc đã hết hạn");
        }

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof CustomUserDetails userDetails)) {
            throw new BadRequestException("Không thể xác định thông tin phiên đăng nhập");
        }

        Long userId = userDetails.getUserId();
        if (userId == null) {
            throw new BadRequestException("Mã người dùng không hợp lệ");
        }

        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));
    }
}
