package com.winter.cloud.gateway.filter;

import com.winter.cloud.common.core.config.TokenConfig;
import com.winter.cloud.common.core.config.WinterConfig;
import com.winter.cloud.common.core.constant.CacheConstants;
import com.winter.cloud.common.core.constant.Constants;
import com.winter.cloud.common.core.constant.HttpStatus;
import com.winter.cloud.common.core.constant.SecurityConstants;
import com.winter.cloud.common.core.utils.JwtUtils;
import com.winter.cloud.common.core.utils.ServletUtils;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.redis.service.RedisService;
import com.winter.cloud.gateway.config.properties.IgnoreWhiteProperties;
import com.winter.cloud.system.api.model.LoginUser;
import io.jsonwebtoken.Claims;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * 网关鉴权（支持 JWT 与 redis UUID 短 token，Redis key 与 TokenService 一致）
 *
 * @author ruoyi
 */
@Component
@RefreshScope
public class AuthFilter implements GlobalFilter, Ordered {
    private static final Logger log = LoggerFactory.getLogger(AuthFilter.class);

    // 排除过滤的 uri 地址，nacos自行添加
    @Autowired
    private IgnoreWhiteProperties ignoreWhite;

    @Autowired
    private RedisService redisService;

    /**
     * Nacos token.*（header/prefix/createType 等）
     */
    @Autowired
    private TokenConfig tokenConfig;

    @Autowired
    private WinterConfig winterConfig;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        ServerHttpRequest.Builder mutate = request.mutate();

        String url = request.getURI().getPath();
        // 跳过不需要验证的路径
        if (StringUtils.matches(url, ignoreWhite.getWhites())) {
            return chain.filter(exchange);
        }
        String token = getToken(request);
        if (StringUtils.isEmpty(token)) {
            return unauthorizedResponse(exchange, "令牌不能为空");
        }

        String userkey;
        String userid;
        String username;
        // redis 短 UUID 不含 '.'；JWT 必含两个 '.'。按配置或形态自动分流
        if (useRedisToken(token)) {
            userkey = token;
            LoginUser loginUser = redisService.getCacheObject(getTokenKey(userkey), LoginUser.class);
            if (loginUser == null) {
                return unauthorizedResponse(exchange, "登录状态已过期");
            }
            Long uid = loginUser.getUserId();
            if (uid == null && loginUser.getUser() != null) {
                uid = loginUser.getUser().getUserId();
            }
            userid = uid == null ? null : uid.toString();
            username = loginUser.getUsername();
            if (StringUtils.isEmpty(username) && loginUser.getUser() != null) {
                username = loginUser.getUser().getUserName();
            }
        } else {
            Claims claims = JwtUtils.parseToken(token);
            if (claims == null) {
                return unauthorizedResponse(exchange, "令牌已过期或验证不正确！");
            }
            userkey = JwtUtils.getUserKey(claims);
            if (!redisService.hasKey(getTokenKey(userkey))) {
                return unauthorizedResponse(exchange, "登录状态已过期");
            }
            userid = JwtUtils.getUserId(claims);
            username = JwtUtils.getUserName(claims);
        }

        if (StringUtils.isEmpty(userid) || StringUtils.isEmpty(username)) {
            return unauthorizedResponse(exchange, "令牌验证失败");
        }

        // 设置用户信息到请求
        addHeader(mutate, SecurityConstants.USER_KEY, userkey);
        addHeader(mutate, SecurityConstants.DETAILS_USER_ID, userid);
        addHeader(mutate, SecurityConstants.DETAILS_USERNAME, username);
        // 内部请求来源参数清除
        removeHeader(mutate, SecurityConstants.FROM_SOURCE);
        return chain.filter(exchange.mutate().request(mutate.build()).build());
    }

    private void addHeader(ServerHttpRequest.Builder mutate, String name, Object value) {
        if (value == null) {
            return;
        }
        String valueStr = value.toString();
        String valueEncode = ServletUtils.urlEncode(valueStr);
        mutate.header(name, valueEncode);
    }

    private void removeHeader(ServerHttpRequest.Builder mutate, String name) {
        mutate.headers(httpHeaders -> httpHeaders.remove(name)).build();
    }

    private Mono<Void> unauthorizedResponse(ServerWebExchange exchange, String msg) {
        log.error("[鉴权异常处理]请求路径:{},错误信息:{}", exchange.getRequest().getPath(), msg);
        return ServletUtils.webFluxResponseWriter(exchange.getResponse(), msg, HttpStatus.UNAUTHORIZED);
    }

    /**
     * 与 TokenService 一致：{@code winter.name:login_tokens:} + uuid
     */
    private String getTokenKey(String token) {
        return winterConfig.joinKey(CacheConstants.LOGIN_TOKEN_KEY) + token;
    }

    /**
     * createType=redis，或 token 形态不是 JWT 时走 Redis UUID
     */
    private boolean useRedisToken(String token) {
        if (Constants.TOKEN_CREATE_REDIS.equalsIgnoreCase(tokenConfig.getCreateType())) {
            return true;
        }
        return StringUtils.isNotEmpty(token) && token.indexOf('.') < 0;
    }

    /**
     * 获取请求token（Header 优先；WebSocket 握手可走 query ?token=）
     */
    private String getToken(ServerHttpRequest request) {
        String header = tokenConfig.getHeader();
        String token = request.getHeaders().getFirst(header);
        // 自定义头未带时，兼容默认 Authorization
        if (StringUtils.isEmpty(token) && !SecurityConstants.AUTHORIZATION_HEADER.equalsIgnoreCase(header)) {
            token = request.getHeaders().getFirst(SecurityConstants.AUTHORIZATION_HEADER);
        }
        // 原生 WebSocket 不便带 Header，允许 query 传 token
        if (StringUtils.isEmpty(token)) {
            token = request.getQueryParams().getFirst("token");
        }
        // 裁剪 Nacos 配置的令牌前缀（默认 Bearer ）
        String prefix = tokenConfig.getPrefix();
        if (StringUtils.isNotEmpty(token) && StringUtils.isNotEmpty(prefix) && token.startsWith(prefix)) {
            token = token.substring(prefix.length());
        }
        return token;
    }

    @Override
    public int getOrder() {
        return -200;
    }
}
