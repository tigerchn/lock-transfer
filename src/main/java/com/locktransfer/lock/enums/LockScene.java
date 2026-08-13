package com.locktransfer.lock.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 分布式锁业务场景。新增业务时在此扩展，保证 Redis key 前缀隔离，便于监控与复用。
 * <p>
 * 最终 lock key 格式：{globalPrefix}:{scenePrefix}:{bizKey}
 * 例如：lock:account:balance:1001
 */
@Getter
@AllArgsConstructor
public enum LockScene {

    /**
     * 账户余额变更共用前缀 account:balance，保证转账/充值/提现互斥，避免流水前后余额记错。
     * scene 枚举仍用于监控打点；真正隔离的是 prefix + bizKey。
     */
    ACCOUNT_TRANSFER("account:balance", "账户转账"),
    ACCOUNT_WITHDRAW("account:balance", "账户提现"),
    ACCOUNT_RECHARGE("account:balance", "账户充值"),
    ACCOUNT_FREEZE("account:freeze", "账户冻结/解冻"),
    INVENTORY_DEDUCT("inventory:deduct", "库存扣减"),
    ORDER_CREATE("order:create", "订单创建"),
    COUPON_CLAIM("coupon:claim", "优惠券领取"),
    CUSTOM("custom", "自定义场景，需配合 sceneCode 使用");

    private final String prefix;
    private final String description;
}
