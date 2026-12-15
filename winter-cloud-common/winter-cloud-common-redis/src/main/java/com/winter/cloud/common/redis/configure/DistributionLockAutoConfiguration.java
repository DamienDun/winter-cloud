package com.winter.cloud.common.redis.configure;

import com.winter.cloud.common.redis.lock.DistributionLockCli;
import org.redisson.api.RedissonClient;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 分布式锁自动配置：classpath 存在 Redisson 且已有 RedissonClient 时生效。
 */
@Configuration
@ConditionalOnClass(name = "org.redisson.api.RedissonClient")
@AutoConfigureAfter(RedissonAutoConfiguration.class)
public class DistributionLockAutoConfiguration {

    @Bean
    @ConditionalOnBean(RedissonClient.class)
    @ConditionalOnMissingBean(DistributionLockCli.class)
    public DistributionLockCli distributionLockCli(RedissonClient redissonClient) {
        return new DistributionLockCli(redissonClient);
    }
}
