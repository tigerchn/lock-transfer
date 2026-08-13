package com.locktransfer.lock.enums;

/**
 * 锁模式。转账等高冲突写场景使用公平锁，避免饥饿。
 */
public enum LockMode {

    /** 可重入非公平锁，吞吐更高 */
    REENTRANT,

    /** 公平锁，按等待顺序获取 */
    FAIR
}
