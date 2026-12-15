package com.pigit.identity.web;

import com.pigit.identity.UserPrincipal;
import com.pigit.identity.application.UserAdminService;
import com.pigit.identity.web.dto.UserDtos.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Users", description = "Quản trị tài khoản và phân quyền.")
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserAdminService userAdminService;

    public UserController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserSummaryResponse> listUsers() {
        return userAdminService.listUsers();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public UserIdMessageResponse createUser(
            @AuthenticationPrincipal UserPrincipal admin,
            @Valid @RequestBody CreateUserRequest body,
            HttpServletRequest request
    ) {
        return userAdminService.createUser(admin, body, request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UserSummaryResponse updateUser(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @Valid @RequestBody UpdateUserRequest body,
            HttpServletRequest request
    ) {
        return userAdminService.updateUser(admin, id, body, request);
    }

    @PatchMapping("/{id}/toggle-active")
    @PreAuthorize("hasRole('ADMIN')")
    public UserToggleActiveResponse toggleActive(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        return userAdminService.toggleActive(admin, id, request);
    }

    @PostMapping("/{id}/reset-password")
    @PreAuthorize("hasRole('ADMIN')")
    public ResetPasswordResponse resetPassword(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            HttpServletRequest request
    ) {
        return userAdminService.resetPassword(admin, id, request);
    }

    @PutMapping("/{id}/farms")
    @PreAuthorize("hasRole('ADMIN')")
    public AssignFarmsResponse assignFarms(
            @AuthenticationPrincipal UserPrincipal admin,
            @PathVariable Long id,
            @Valid @RequestBody AssignFarmsRequest body,
            HttpServletRequest request
    ) {
        return userAdminService.assignFarms(admin, id, body, request);
    }
}