package com.locktransfer.modules.account.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@Schema(description = "账户流水")
public class AccountFlowVO {

    @Schema(description = "流水号")
    private String flowNo;

    @Schema(description = "业务请求号")
    private String requestNo;

    @Schema(description = "本方用户ID")
    private Long userId;

    @Schema(description = "对方用户ID，充值/提现为空")
    private Long oppositeUserId;

    @Schema(description = "操作类型：TRANSFER_OUT / TRANSFER_IN / RECHARGE / WITHDRAW")
    private String opType;

    @Schema(description = "发生额")
    private BigDecimal amount;

    @Schema(description = "变动前余额")
    private BigDecimal balanceBefore;

    @Schema(description = "变动后余额")
    private BigDecimal balanceAfter;

    @Schema(description = "备注")
    private String remark;

    @Schema(description = "记账时间")
    private LocalDateTime createdAt;
}
