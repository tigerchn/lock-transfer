package com.locktransfer.common.util;

import cn.hutool.core.lang.Snowflake;
import cn.hutool.core.net.NetUtil;
import cn.hutool.core.util.IdUtil;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Slf4j
@Component
public class IdGenerator {

    private static final String WORKER_SEQ_KEY = "lock-transfer:snowflake:worker-seq";

    private final StringRedisTemplate stringRedisTemplate;
    private final long configuredWorkerId;
    private final long configuredDatacenterId;

    private Snowflake snowflake;

    public IdGenerator(
            StringRedisTemplate stringRedisTemplate,
            @Value("${id.worker-id:-1}") long configuredWorkerId,
            @Value("${id.datacenter-id:-1}") long configuredDatacenterId) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.configuredWorkerId = configuredWorkerId;
        this.configuredDatacenterId = configuredDatacenterId;
    }

    @PostConstruct
    public void init() {
        long workerId;
        long datacenterId;
        if (configuredWorkerId >= 0 && configuredDatacenterId >= 0) {
            workerId = requireRange(configuredWorkerId, "id.worker-id");
            datacenterId = requireRange(configuredDatacenterId, "id.datacenter-id");
        } else {
            long[] ids = allocateWorker();
            workerId = ids[0];
            datacenterId = ids[1];
        }
        this.snowflake = IdUtil.getSnowflake(workerId, datacenterId);
        log.info("snowflake initialized, workerId={}, datacenterId={}", workerId, datacenterId);
    }

    public String nextId() {
        return snowflake.nextIdStr();
    }

    private long[] allocateWorker() {
        try {
            Long seq = stringRedisTemplate.opsForValue().increment(WORKER_SEQ_KEY);
            if (seq == null) {
                return fallbackIds();
            }
            long value = Math.floorMod(seq - 1, 1024);
            return new long[] {value % 32, (value / 32) % 32};
        } catch (Exception ex) {
            log.warn("allocate snowflake worker from redis failed, fallback to host hash", ex);
            return fallbackIds();
        }
    }

    private long[] fallbackIds() {
        String host = StringUtils.hasText(NetUtil.getLocalHostName())
                ? NetUtil.getLocalHostName()
                : "localhost";
        long pid = ProcessHandle.current().pid();
        long hash = Math.floorMod((long) (host + ":" + pid).hashCode(), 1024);
        return new long[] {hash % 32, (hash / 32) % 32};
    }

    private long requireRange(long value, String name) {
        if (value < 0 || value > 31) {
            throw new IllegalStateException(name + " must be between 0 and 31");
        }
        return value;
    }
}
