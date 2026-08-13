package com.locktransfer.lock.annotation;

import com.locktransfer.lock.enums.LockMode;
import com.locktransfer.lock.enums.LockScene;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.concurrent.TimeUnit;

/**
 * 可复用的分布式锁注解。通过 {@link #scene()} 隔离业务，避免不同模块锁 key 碰撞。
 * <p>
 * 多 key 会按字典序加锁，防止交叉加锁导致死锁。切面优先级高于事务，保证：
 * 加锁 → 开启事务 → 业务 → 提交事务 → 释放锁。
 * <pre>
 * &#64;DistributedLock(scene = LockScene.ACCOUNT_TRANSFER, keys = {"#cmd.fromUserId", "#cmd.toUserId"})
 * public TransferVO transfer(TransferCommand cmd) { ... }
 *
 * &#64;DistributedLock(scene = LockScene.INVENTORY_DEDUCT, keys = "#skuId")
 * public void deduct(Long skuId, int qty) { ... }
 *
 * &#64;DistributedLock(scene = LockScene.CUSTOM, sceneCode = "sms:send", keys = "#mobile")
 * public void sendSms(String mobile) { ... }
 * </pre>
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface DistributedLock {

    /**
     * 锁场景。决定 Redis key 业务前缀，监控可按 scene 打点。
     */
    LockScene scene();

    /**
     * 自定义场景编码。仅当 {@link #scene()} 为 {@link LockScene#CUSTOM} 时生效，
     * 便于业务方不改枚举即可接入新场景。
     */
    String sceneCode() default "";

    /**
     * 锁 key 的 SpEL，支持多个。表达式结果为 Collection 时会展开。
     * 例：{"#cmd.fromUserId", "#cmd.toUserId"} 或 "#userId"
     */
    String[] keys();

    /**
     * 等待获取锁的最长时间。多个 key 共用同一 deadline。
     */
    long waitTime() default -1;

    /**
     * 锁租约。-1 启用 Redisson 看门狗自动续期，适合执行时间不确定的业务。
     */
    long leaseTime() default -1;

    TimeUnit timeUnit() default TimeUnit.SECONDS;

    LockMode mode() default LockMode.FAIR;
}
