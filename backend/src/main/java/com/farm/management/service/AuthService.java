package com.farm.management.service;

import com.farm.management.dto.request.ChangePasswordRequest;
import com.farm.management.dto.request.LoginRequest;
import com.farm.management.dto.request.UpdateProfileRequest;
import com.farm.management.dto.response.LoginResponse;
import com.farm.management.dto.response.MessageResponse;
import com.farm.management.dto.response.UpdateProfileResponse;
import com.farm.management.dto.response.UserProfileResponse;
import com.farm.management.security.UserPrincipal;

public interface AuthService {

    LoginResponse login(LoginRequest request, String ipAddress);

    UserProfileResponse me(UserPrincipal principal);

    UpdateProfileResponse updateProfile(UserPrincipal principal, UpdateProfileRequest request);

    MessageResponse changePassword(UserPrincipal principal, ChangePasswordRequest request, String ipAddress);
}
