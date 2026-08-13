package com.locktransfer.modules.account.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@Schema(description = "充值/提现结果")
public class FundChangeVO {

    @Schema(description = "是否为幂等命中")
    private Boolean idempotentHit;

    @Schema(description = "操作类型：RECHARGE / WITHDRAW")
    private String opType;

    @Schema(description = "业务请求号")
    private String requestNo;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "发生额")
    private BigDecimal amount;

    @Schema(description = "变动前余额")
    private BigDecimal balanceBefore;

    @Schema(description = "变动后余额")
    private BigDecimal balanceAfter;

    @Schema(description = "流水号")
    private String flowNo;

    @Schema(description = "完成时间")
    private LocalDateTime finishedAt;
}
