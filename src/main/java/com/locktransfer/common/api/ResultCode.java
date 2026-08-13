package com.locktransfer.common.api;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public enum ResultCode {

    SUCCESS("00000", "成功"),
    BAD_REQUEST("A0400", "请求参数错误"),
    UNAUTHORIZED("A0401", "未授权"),
    NOT_FOUND("A0404", "资源不存在"),
    TOO_MANY_REQUESTS("A0429", "请求过于频繁"),
    SYSTEM_ERROR("B0001", "系统繁忙，请稍后重试"),

    ACCOUNT_NOT_FOUND("A1001", "账户不存在"),
    ACCOUNT_SAME("A1003", "不能向自己转账"),
    INSUFFICIENT_BALANCE("A1004", "余额不足"),
    AMOUNT_INVALID("A1005", "转账金额不合法"),
    BALANCE_CONFLICT("A1006", "账户余额已变更，请重试"),
    IDEMPOTENT_CONFLICT("A1007", "重复请求处理中，请稍后查询"),
    IDEMPOTENT_PAYLOAD_MISMATCH("A1008", "同一请求号已用于不同业务内容"),

    LOCK_ACQUIRE_FAILED("C0001", "系统繁忙，获取业务锁失败，请稍后重试");

    private final String code;
    private final String message;
}
