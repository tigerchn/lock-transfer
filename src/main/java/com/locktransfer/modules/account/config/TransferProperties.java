package com.locktransfer.modules.account.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Data
@Component
@ConfigurationProperties(prefix = "transfer")
public class TransferProperties {

    /**
     * 单笔转账上限，生产按风控要求调整。
     */
    private BigDecimal maxAmount = new BigDecimal("1000000.00");

    private BigDecimal maxRechargeAmount = new BigDecimal("1000000.00");

    private BigDecimal maxWithdrawAmount = new BigDecimal("1000000.00");
}
