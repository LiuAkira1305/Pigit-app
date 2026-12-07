package com.farm.management.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Getter 
@Builder
@Setter
@AllArgsConstructor 
@NoArgsConstructor 
public class UpdateProfileResponse {
    @Schema(description = "Thông báo kết quả", example = "Đã cập nhật hồ sơ thành công")
    private String message;

    @Schema(description = "Họ tên sau khi cập nhật", example = "Nguyễn Văn A")
    private String name;

    @Schema(description = "Email sau khi cập nhật", example = "admin@pigit.vn")
    private String email;
}
