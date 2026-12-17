package com.winter.cloud.common.core.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * 核心配置自动装配：注册 {@link WinterConfig}、{@link TokenConfig}，
 * 避免各微服务因包扫描不到 {@code com.winter.cloud.common.core.config} 而需显式 {@code @Import}。
 */
@Configuration
@EnableConfigurationProperties({WinterConfig.class, TokenConfig.class})
public class WinterCoreAutoConfiguration {
}
