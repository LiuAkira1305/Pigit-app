package com.farm.management.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;

@Getter 
@Builder
@Setter 
@AllArgsConstructor     
@NoArgsConstructor  
public class MessageResponse {
    @Schema(description = "Thông báo kết quả xử lý", example = "Đă đăng xuất")
    private String message;
}
