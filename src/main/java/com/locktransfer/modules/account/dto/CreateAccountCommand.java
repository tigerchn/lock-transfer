package com.locktransfer.modules.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "开户请求")
public class CreateAccountCommand {

    @NotBlank(message = "不能为空")
    @Size(max = 32)
    @Schema(description = "用户编号", example = "U1004")
    private String userNo;

    @NotBlank(message = "不能为空")
    @Size(max = 64)
    @Schema(description = "用户名", example = "Dave")
    private String username;

    @NotNull
    @DecimalMin(value = "0.00", message = "不能为负")
    @Schema(description = "初始余额", example = "1000.00")
    private BigDecimal balance;
}
