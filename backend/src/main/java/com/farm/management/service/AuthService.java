package com.farm.management.service;

import com.farm.management.dto.request.LoginRequest;
import com.farm.management.dto.request.RefreshTokenRequest;
import com.farm.management.dto.request.RegisterRequest;
import com.farm.management.dto.response.AuthResponse;
import com.farm.management.entity.User;

public interface AuthService {
    AuthResponse login(LoginRequest request);
    AuthResponse register(RegisterRequest request);
    AuthResponse refreshToken(RefreshTokenRequest request);
    User getCurrentUser();
}
