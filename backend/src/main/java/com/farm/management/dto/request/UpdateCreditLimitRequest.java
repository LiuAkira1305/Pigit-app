package com.farm.management.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateCreditLimitRequest {
    @NotNull(message = "Hạn mức nợ là bắt buộc.")
    @Min(value = 0, message = "Hạn mức nợ không được âm.")
    @Schema(description = "Hạn mức nợ của khách hàng", example = "50000000")
    private Long creditLimit;

    public long getCreditLimit() {
        return creditLimit;
    }

    public void setCreditLimit(long creditLimit) {
        this.creditLimit = creditLimit;
    }
}
