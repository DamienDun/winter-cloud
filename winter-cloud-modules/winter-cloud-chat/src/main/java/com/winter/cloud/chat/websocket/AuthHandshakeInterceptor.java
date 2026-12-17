package com.winter.cloud.chat.websocket;

import com.winter.cloud.chat.constant.ChatConstants;
import com.winter.cloud.common.core.config.TokenConfig;
import com.winter.cloud.common.core.config.WinterConfig;
import com.winter.cloud.common.core.constant.CacheConstants;
import com.winter.cloud.common.core.constant.Constants;
import com.winter.cloud.common.core.constant.SecurityConstants;
import com.winter.cloud.common.core.utils.JwtUtils;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.redis.service.RedisService;
import com.winter.cloud.system.api.model.LoginUser;
import io.jsonwebtoken.Claims;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

import javax.servlet.http.HttpServletRequest;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * WS 握手鉴权：优先网关透传 Header，其次 query/header token（兼容 jwt / redis）
 */
@Component
public class AuthHandshakeInterceptor implements HandshakeInterceptor {

    private final RedisService redisService;

    private final TokenConfig tokenConfig;

    private final WinterConfig winterConfig;

    public AuthHandshakeInterceptor(RedisService redisService, TokenConfig tokenConfig, WinterConfig winterConfig) {
        this.redisService = redisService;
        this.tokenConfig = tokenConfig;
        this.winterConfig = winterConfig;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String userId = header(request, SecurityConstants.DETAILS_USER_ID);
        String username = header(request, SecurityConstants.DETAILS_USERNAME);
        if (StringUtils.isEmpty(userId) && request instanceof ServletServerHttpRequest) {
            HttpServletRequest servletRequest = ((ServletServerHttpRequest) request).getServletRequest();
            String token = servletRequest.getParameter("token");
            if (StringUtils.isEmpty(token)) {
                String headerName = tokenConfig.getHeader();
                token = servletRequest.getHeader(headerName);
                if (StringUtils.isEmpty(token) && !SecurityConstants.AUTHORIZATION_HEADER.equalsIgnoreCase(headerName)) {
                    token = servletRequest.getHeader(SecurityConstants.AUTHORIZATION_HEADER);
                }
            }
            String prefix = tokenConfig.getPrefix();
            if (StringUtils.isNotEmpty(token) && StringUtils.isNotEmpty(prefix) && token.startsWith(prefix)) {
                token = token.substring(prefix.length()).trim();
            }
            if (StringUtils.isNotEmpty(token)) {
                if (useRedisToken(token)) {
                    LoginUser loginUser = redisService.getCacheObject(tokenKey(token), LoginUser.class);
                    if (loginUser != null) {
                        Long uid = loginUser.getUserId();
                        if (uid == null && loginUser.getUser() != null) {
                            uid = loginUser.getUser().getUserId();
                        }
                        userId = uid == null ? null : uid.toString();
                        username = loginUser.getUsername();
                        if (StringUtils.isEmpty(username) && loginUser.getUser() != null) {
                            username = loginUser.getUser().getUserName();
                        }
                    }
                } else {
                    Claims claims = JwtUtils.parseToken(token);
                    if (claims != null) {
                        String userKey = JwtUtils.getUserKey(claims);
                        if (Boolean.TRUE.equals(redisService.hasKey(tokenKey(userKey)))) {
                            userId = JwtUtils.getUserId(claims);
                            username = JwtUtils.getUserName(claims);
                        }
                    }
                }
            }
        }
        if (StringUtils.isEmpty(userId)) {
            return false;
        }
        attributes.put(ChatConstants.WS_ATTR_USER_ID, Long.valueOf(userId));
        attributes.put(ChatConstants.WS_ATTR_USERNAME, username);
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // no-op
    }

    private String tokenKey(String uuid) {
        return winterConfig.joinKey(CacheConstants.LOGIN_TOKEN_KEY) + uuid;
    }

    private boolean useRedisToken(String token) {
        if (Constants.TOKEN_CREATE_REDIS.equalsIgnoreCase(tokenConfig.getCreateType())) {
            return true;
        }
        return StringUtils.isNotEmpty(token) && token.indexOf('.') < 0;
    }

    private String header(ServerHttpRequest request, String name) {
        String v = request.getHeaders().getFirst(name);
        if (StringUtils.isEmpty(v)) {
            return v;
        }
        try {
            return URLDecoder.decode(v, StandardCharsets.UTF_8.name());
        } catch (Exception e) {
            return v;
        }
    }
}
