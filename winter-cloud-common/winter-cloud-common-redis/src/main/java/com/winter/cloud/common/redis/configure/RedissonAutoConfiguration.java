package com.winter.cloud.common.redis.configure;

import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * Redisson 客户端自动配置，读取 spring.redis.*。
 * <p>
 * 业务模块需显式引入 redisson 依赖后才会生效。
 * </p>
 */
@Configuration
@ConditionalOnClass(name = "org.redisson.api.RedissonClient")
public class RedissonAutoConfiguration {

    @Bean(destroyMethod = "shutdown")
    @ConditionalOnMissingBean(RedissonClient.class)
    public RedissonClient redissonClient(@Value("${spring.redis.host:127.0.0.1}") String host,
                                         @Value("${spring.redis.port:6379}") int port,
                                         @Value("${spring.redis.password:}") String password,
                                         @Value("${spring.redis.database:0}") int database) {
        Config config = new Config();
        String address = "redis://" + host + ":" + port;
        config.useSingleServer()
                .setAddress(address)
                .setDatabase(database);
        if (StringUtils.hasText(password)) {
            config.useSingleServer().setPassword(password);
        }
        return Redisson.create(config);
    }
}
