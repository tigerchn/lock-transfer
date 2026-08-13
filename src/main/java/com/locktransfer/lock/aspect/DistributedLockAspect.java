package com.locktransfer.lock.aspect;

import com.locktransfer.common.exception.LockAcquireException;
import com.locktransfer.lock.annotation.DistributedLock;
import com.locktransfer.lock.enums.LockMode;
import com.locktransfer.lock.key.LockKeyBuilder;
import com.locktransfer.lock.properties.LockProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * 锁切面必须包在事务之外：先加锁再开事务，提交后再释放，避免超卖/重复扣款。
 * 与 {@code @Transactional} 分属不同 Bean 时天然满足该顺序；同方法叠加时依赖本切面更高优先级。
 */
@Slf4j
@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 50)
@RequiredArgsConstructor
public class DistributedLockAspect {

    private final RedissonClient redissonClient;
    private final LockKeyBuilder lockKeyBuilder;
    private final LockProperties lockProperties;

    @Around("@annotation(distributedLock)")
    public Object around(ProceedingJoinPoint joinPoint, DistributedLock distributedLock) throws Throwable {
        List<String> keys = lockKeyBuilder.build(joinPoint, distributedLock);
        String scene = lockKeyBuilder.resolveSceneCode(distributedLock);
        TimeUnit unit = distributedLock.timeUnit();
        long waitTime = distributedLock.waitTime() < 0
                ? lockProperties.getDefaultWaitSeconds()
                : distributedLock.waitTime();
        long leaseTime = distributedLock.leaseTime() < 0
                ? lockProperties.getDefaultLeaseSeconds()
                : distributedLock.leaseTime();

        List<RLock> acquired = new ArrayList<>(keys.size());
        long deadlineNanos = System.nanoTime() + unit.toNanos(waitTime);
        long start = System.nanoTime();
        try {
            for (String key : keys) {
                RLock lock = createLock(key, distributedLock.mode());
                long remainingNanos = deadlineNanos - System.nanoTime();
                if (remainingNanos <= 0) {
                    throw new LockAcquireException(scene, keys);
                }
                boolean locked;
                try {
                    locked = tryLock(lock, remainingNanos, leaseTime, unit);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new LockAcquireException(scene, keys);
                }
                if (!locked) {
                    throw new LockAcquireException(scene, keys);
                }
                acquired.add(lock);
            }
            log.debug("lock acquired, scene={}, keys={}, costMs={}",
                    scene, keys, (System.nanoTime() - start) / 1_000_000);
            return joinPoint.proceed();
        } finally {
            unlockReverse(acquired);
        }
    }

    private RLock createLock(String key, LockMode mode) {
        return mode == LockMode.FAIR
                ? redissonClient.getFairLock(key)
                : redissonClient.getLock(key);
    }

    private boolean tryLock(RLock lock, long remainingNanos, long leaseTime, TimeUnit unit) throws InterruptedException {
        long waitNanos = Math.max(remainingNanos, 0);
        if (leaseTime < 0) {
            return lock.tryLock(waitNanos, TimeUnit.NANOSECONDS);
        }
        return lock.tryLock(waitNanos, unit.toNanos(leaseTime), TimeUnit.NANOSECONDS);
    }

    private void unlockReverse(List<RLock> acquired) {
        for (int i = acquired.size() - 1; i >= 0; i--) {
            RLock lock = acquired.get(i);
            try {
                if (lock.isHeldByCurrentThread()) {
                    lock.unlock();
                }
            } catch (Exception ex) {
                log.error("unlock failed, key={}", lock.getName(), ex);
            }
        }
    }
}
