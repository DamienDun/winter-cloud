package com.winter.cloud.gateway.config.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

/**
 * Nginx 对外文档/API 前缀（如 /apis）。
 * Knife4j swagger-config 返回的 url 默认是网关根路径，需按此前缀改写。
 */
@Component
@RefreshScope
@ConfigurationProperties(prefix = "knife4j.gateway")
public class DocPathPrefixProperties {

    /**
     * 对外访问前缀，例如 /apis；为空则不改写。
     */
    private String docPathPrefix = "";

    public String getDocPathPrefix() {
        return docPathPrefix;
    }

    public void setDocPathPrefix(String docPathPrefix) {
        this.docPathPrefix = docPathPrefix;
    }
}
