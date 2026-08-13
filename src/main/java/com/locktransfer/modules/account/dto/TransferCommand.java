package com.locktransfer.modules.account.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Schema(description = "转账请求")
public class TransferCommand {

    @NotBlank(message = "不能为空")
    @Pattern(regexp = "^[A-Za-z0-9_-]{8,64}$", message = "仅允许字母数字下划线和中划线，8-64位")
    @Schema(description = "业务请求号，同一请求号幂等", example = "T202608130001")
    private String requestNo;

    @NotNull(message = "不能为空")
    @Schema(description = "付款用户ID", example = "1001")
    private Long fromUserId;

    @NotNull(message = "不能为空")
    @Schema(description = "收款用户ID", example = "1002")
    private Long toUserId;

    @NotNull(message = "不能为空")
    @DecimalMin(value = "0.01", message = "必须大于等于0.01")
    @Digits(integer = 15, fraction = 2, message = "最多两位小数")
    @Schema(description = "转账金额，单位元", example = "100.00")
    private BigDecimal amount;

    @Size(max = 256, message = "最长256位")
    @Schema(description = "备注", example = "还款")
    private String remark;
}
