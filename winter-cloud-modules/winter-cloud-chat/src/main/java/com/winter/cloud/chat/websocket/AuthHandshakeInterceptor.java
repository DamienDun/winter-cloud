package com.winter.cloud.chat.websocket;

import com.winter.cloud.chat.constant.ChatConstants;
import com.winter.cloud.common.core.constant.CacheConstants;
import com.winter.cloud.common.core.constant.SecurityConstants;
import com.winter.cloud.common.core.constant.TokenConstants;
import com.winter.cloud.common.core.utils.JwtUtils;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.redis.service.RedisService;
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
 * WS 握手鉴权：优先网关透传 Header，其次 query token
 */
@Component
public class AuthHandshakeInterceptor implements HandshakeInterceptor {

    private final RedisService redisService;

    public AuthHandshakeInterceptor(RedisService redisService) {
        this.redisService = redisService;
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
                token = servletRequest.getHeader(SecurityConstants.AUTHORIZATION_HEADER);
            }
            if (StringUtils.isNotEmpty(token) && token.startsWith(TokenConstants.PREFIX)) {
                token = token.substring(TokenConstants.PREFIX.length());
            }
            if (StringUtils.isNotEmpty(token)) {
                Claims claims = JwtUtils.parseToken(token);
                if (claims != null) {
                    String userKey = JwtUtils.getUserKey(claims);
                    if (Boolean.TRUE.equals(redisService.hasKey(CacheConstants.LOGIN_TOKEN_KEY + userKey))) {
                        userId = JwtUtils.getUserId(claims);
                        username = JwtUtils.getUserName(claims);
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
