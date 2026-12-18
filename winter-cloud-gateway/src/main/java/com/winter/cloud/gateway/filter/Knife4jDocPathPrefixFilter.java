package com.winter.cloud.gateway.filter;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.gateway.config.properties.DocPathPrefixProperties;
import org.reactivestreams.Publisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.http.server.reactive.ServerHttpResponseDecorator;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * 改写 Knife4j {@code /v3/api-docs/swagger-config} 响应里的 urls。
 * <p>Nginx 挂了 /apis 后，Referer 前缀探测经常失败，浏览器仍请求
 * {@code /winter-auth/...} 而不是 {@code /apis/winter-auth/...}。</p>
 */
@Component
public class Knife4jDocPathPrefixFilter implements WebFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(Knife4jDocPathPrefixFilter.class);

    private static final String SWAGGER_CONFIG_PATH = "/v3/api-docs/swagger-config";

    private final DocPathPrefixProperties properties;
    private final ObjectMapper objectMapper;

    public Knife4jDocPathPrefixFilter(DocPathPrefixProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        String prefix = normalizePrefix(properties.getDocPathPrefix());
        String path = exchange.getRequest().getURI().getPath();
        if (StringUtils.isEmpty(prefix) || !SWAGGER_CONFIG_PATH.equals(path)) {
            return chain.filter(exchange);
        }

        ServerHttpResponse original = exchange.getResponse();
        DataBufferFactory bufferFactory = original.bufferFactory();
        ServerHttpResponseDecorator decorated = new ServerHttpResponseDecorator(original) {
            @Override
            public Mono<Void> writeWith(Publisher<? extends DataBuffer> body) {
                return Flux.from(body).collectList().flatMap(dataBuffers -> {
                    DataBuffer joined = bufferFactory.join(dataBuffers);
                    byte[] content = new byte[joined.readableByteCount()];
                    joined.read(content);
                    DataBufferUtils.release(joined);
                    byte[] rewritten = rewriteSwaggerConfig(content, prefix);
                    getDelegate().getHeaders().setContentLength(rewritten.length);
                    return super.writeWith(Mono.just(bufferFactory.wrap(rewritten)));
                });
            }
        };
        return chain.filter(exchange.mutate().response(decorated).build());
    }

    private byte[] rewriteSwaggerConfig(byte[] content, String prefix) {
        try {
            JsonNode root = objectMapper.readTree(content);
            JsonNode urls = root.get("urls");
            if (urls != null && urls.isArray()) {
                for (JsonNode item : urls) {
                    if (!(item instanceof ObjectNode)) {
                        continue;
                    }
                    ObjectNode obj = (ObjectNode) item;
                    String url = obj.path("url").asText(null);
                    if (StringUtils.isEmpty(url) || !url.startsWith("/")) {
                        continue;
                    }
                    // 已带前缀则跳过，避免 /apis/apis
                    if (url.equals(prefix) || url.startsWith(prefix + "/")) {
                        continue;
                    }
                    obj.put("url", prefix + url);
                }
            }
            return objectMapper.writeValueAsBytes(root);
        } catch (Exception e) {
            log.warn("改写 swagger-config 前缀失败，返回原文: {}", e.getMessage());
            return content;
        }
    }

    private static String normalizePrefix(String raw) {
        if (raw == null) {
            return "";
        }
        String p = raw.trim();
        if (p.isEmpty() || "/".equals(p)) {
            return "";
        }
        if (!p.startsWith("/")) {
            p = "/" + p;
        }
        while (p.endsWith("/") && p.length() > 1) {
            p = p.substring(0, p.length() - 1);
        }
        return p;
    }

    @Override
    public int getOrder() {
        // 晚于静态资源 Filter，覆盖控制器写出的 swagger-config
        return Ordered.LOWEST_PRECEDENCE - 10;
    }
}
