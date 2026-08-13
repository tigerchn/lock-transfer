package com.locktransfer.modules.account.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 用户流水操作类型。
 */
@Getter
@AllArgsConstructor
public enum OpType {

    TRANSFER_OUT("转账转出"),
    TRANSFER_IN("转账转入"),
    RECHARGE("充值"),
    WITHDRAW("提现");

    private final String desc;
}
