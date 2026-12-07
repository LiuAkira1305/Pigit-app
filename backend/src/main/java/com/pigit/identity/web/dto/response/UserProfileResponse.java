package com.pigit.identity.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Getter 
@Setter 
@Builder 
@AllArgsConstructor 
@NoArgsConstructor 
public class UserProfileResponse {
    @Schema(description = "ID nội bộ của người dùng", example = "1")
    private Long userId;

    @Schema(description = "Mã hiển thị người dùng", example = "PIGIT-001")
    private String id;

    @Schema(description = "Họ và tên", example = "Nguyễn Văn A")
    private String name;

    @Schema(description = "Số điện thoại", example = "0905214387")
    private String phone;

    @Schema(description = "Email liên hệ", example = "admin@pigit.vn")
    private String email;

    @Schema(description = "Mã vai trò", example = "ADMIN")
    private String roleCode;

    @Schema(description = "Tên hiển thị vai trò", example = "Chủ đại lý")
    private String role;

    @Schema(description = "Ký tự đại diện avatar", example = "N")
    private String avatarText;

    @Schema(description = "Đường dẫn mặc định sau khi đăng nhập", example = "/admin/menu")
    private String defaultRoute;
}
