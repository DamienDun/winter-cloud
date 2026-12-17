package com.winter.cloud.common.security.feign;

import feign.RequestInterceptor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Feign 配置注册（随 common-security 自动装配）
 *
 * @author ruoyi
 */
@Configuration
public class FeignAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(FeignRequestInterceptor.class)
    public FeignRequestInterceptor requestInterceptor() {
        return new FeignRequestInterceptor();
    }
}
