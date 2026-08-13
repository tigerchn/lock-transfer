package com.locktransfer.modules.account.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@Schema(description = "账户信息")
public class AccountVO {

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "用户编号")
    private String userNo;

    @Schema(description = "用户名")
    private String username;

    @Schema(description = "当前可用余额")
    private BigDecimal balance;

    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
