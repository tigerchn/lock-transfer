package com.locktransfer.lock.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "lock")
public class LockProperties {

    /**
     * 全局锁 key 前缀，与 scene 前缀拼接后形成最终 Redis key。
     */
    private String keyPrefix = "lock";

    private long defaultWaitSeconds = 5;

    /**
     * -1 表示使用 Redisson 看门狗自动续期。
     */
    private long defaultLeaseSeconds = -1;
}
