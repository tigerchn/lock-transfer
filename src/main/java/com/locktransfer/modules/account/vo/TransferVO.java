package com.locktransfer.modules.account.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@Schema(description = "转账结果")
public class TransferVO {

    @Schema(description = "是否为幂等命中（重复请求直接返回上次结果）")
    private Boolean idempotentHit;

    @Schema(description = "业务请求号")
    private String requestNo;

    @Schema(description = "付款用户ID")
    private Long fromUserId;

    @Schema(description = "收款用户ID")
    private Long toUserId;

    @Schema(description = "转账金额")
    private BigDecimal amount;

    @Schema(description = "付款方变动后余额")
    private BigDecimal fromBalanceAfter;

    @Schema(description = "收款方变动后余额")
    private BigDecimal toBalanceAfter;

    @Schema(description = "付款方流水号")
    private String outFlowNo;

    @Schema(description = "收款方流水号")
    private String inFlowNo;

    @Schema(description = "完成时间")
    private LocalDateTime transferredAt;
}
