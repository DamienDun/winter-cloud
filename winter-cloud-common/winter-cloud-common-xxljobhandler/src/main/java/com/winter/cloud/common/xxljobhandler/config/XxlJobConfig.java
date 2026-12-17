package com.winter.cloud.common.xxljobhandler.config;

import com.xxl.job.core.executor.impl.XxlJobSpringExecutor;
import lombok.Getter;
import lombok.Setter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * XXL-JOB 执行器公共配置（前缀 xxljob）。
 * 各服务通过 Nacos 配置 appname / port 等差异项；业务 {@code @XxlJob} Handler 仍放在各自模块。
 */
@ConfigurationProperties(prefix = XxlJobConfig.PREFIX)
@Configuration
@ConditionalOnProperty(name = "xxljob.enable", havingValue = "true")
@Getter
@Setter
public class XxlJobConfig {

    public static final String PREFIX = "xxljob";

    private final Logger log = LoggerFactory.getLogger(XxlJobConfig.class);

    private String addresses;

    private String accessToken;

    private String appname;

    private String address;

    private String ip;

    private int port;

    private String logPath;

    private int logRetentionDays;

    @Bean
    public XxlJobSpringExecutor xxlJobExecutor() {
        log.info(">>>>>>>>>>> xxl-job executor init, appname={}, admin={}", appname, addresses);
        XxlJobSpringExecutor executor = new XxlJobSpringExecutor();
        executor.setAdminAddresses(addresses);
        executor.setAppname(appname);
        executor.setAddress(address);
        executor.setIp(ip);
        executor.setPort(port);
        executor.setAccessToken(accessToken);
        executor.setLogPath(logPath);
        executor.setLogRetentionDays(logRetentionDays);
        return executor;
    }
}
