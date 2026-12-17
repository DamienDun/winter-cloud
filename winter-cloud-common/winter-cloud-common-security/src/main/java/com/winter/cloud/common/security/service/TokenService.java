package com.winter.cloud.common.security.service;

import com.winter.cloud.common.core.config.TokenConfig;
import com.winter.cloud.common.core.config.WinterConfig;
import com.winter.cloud.common.core.constant.CacheConstants;
import com.winter.cloud.common.core.constant.Constants;
import com.winter.cloud.common.core.constant.SecurityConstants;
import com.winter.cloud.common.core.utils.JwtUtils;
import com.winter.cloud.common.core.utils.ServletUtils;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.core.utils.ip.IpUtils;
import com.winter.cloud.common.core.utils.uuid.IdUtils;
import com.winter.cloud.common.redis.service.RedisService;
import com.winter.cloud.common.security.utils.SecurityUtils;
import com.winter.cloud.system.api.domain.SysUser;
import com.winter.cloud.system.api.model.LoginUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * token 验证处理。
 * <p>
 * 由 {@link TokenConfig#getCreateType()} 决定签发方式：
 * <ul>
 *   <li>{@code jwt}：返回 JWT；Redis 用 JWT 内 user_key（UUID）存 LoginUser</li>
 *   <li>{@code redis}：直接返回短 UUID；Redis 用该 UUID 存 LoginUser</li>
 * </ul>
 * Redis key 统一为 {@code WinterConfig.joinKey(login_tokens:) + uuid}。
 * </p>
 *
 * @author ruoyi
 */
@Component
public class TokenService {
    private static final Logger log = LoggerFactory.getLogger(TokenService.class);

    protected static final long MILLIS_SECOND = 1000;

    protected static final long MILLIS_MINUTE = 60 * MILLIS_SECOND;

    private final static Long TOKEN_REFRESH_THRESHOLD_MINUTES = CacheConstants.REFRESH_TIME * MILLIS_MINUTE;

    @Autowired
    private RedisService redisService;

    @Autowired
    private TokenConfig tokenConfig;

    @Autowired
    private WinterConfig winterConfig;

    private boolean redisMode() {
        return Constants.TOKEN_CREATE_REDIS.equalsIgnoreCase(tokenConfig.getCreateType());
    }

    /**
     * 是否按 Redis UUID 令牌处理：配置为 redis，或令牌形态不是 JWT（不含 {@code .}）。
     */
    private boolean useRedisToken(String token) {
        if (redisMode()) {
            return true;
        }
        return StringUtils.isNotEmpty(token) && token.indexOf('.') < 0;
    }

    /** 有效期分钟数，优先 TokenConfig.expireTime */
    private long expireMinutes() {
        int configured = tokenConfig.getExpireTime();
        return configured > 0 ? configured : CacheConstants.EXPIRATION;
    }

    /**
     * 登录缓存 key：{@code {winter.name}:login_tokens:{uuid}
     */
    public String getTokenKey(String uuid) {
        return winterConfig.joinKey(CacheConstants.LOGIN_TOKEN_KEY) + uuid;
    }

    /**
     * 创建令牌
     */
    public Map<String, Object> createToken(LoginUser loginUser) {
        String token = IdUtils.fastUUID();
        SysUser sysUser = loginUser.getUser();
        Long userId = sysUser != null ? sysUser.getUserId() : loginUser.getUserId();
        String userName = sysUser != null ? sysUser.getUserName() : loginUser.getUsername();
        loginUser.setToken(token);
        loginUser.setUserId(userId);
        loginUser.setUsername(userName);
        if (loginUser.getDeptId() == null && sysUser != null) {
            loginUser.setDeptId(sysUser.getDeptId());
        }
        loginUser.setIpaddr(IpUtils.getIpAddr());
        refreshToken(loginUser);

        Map<String, Object> rspMap = new HashMap<String, Object>();
        if (redisMode()) {
            // redis 模式：客户端直接持有短 UUID
            rspMap.put("access_token", token);
        } else {
            Map<String, Object> claimsMap = new HashMap<String, Object>();
            claimsMap.put(SecurityConstants.USER_KEY, token);
            claimsMap.put(SecurityConstants.DETAILS_USER_ID, userId);
            claimsMap.put(SecurityConstants.DETAILS_USERNAME, userName);
            rspMap.put("access_token", JwtUtils.createToken(claimsMap));
        }
        rspMap.put("expires_in", expireMinutes());
        return rspMap;
    }

    /**
     * 获取用户身份信息
     *
     * @return 用户信息
     */
    public LoginUser getLoginUser() {
        return getLoginUser(ServletUtils.getRequest());
    }

    /**
     * 获取用户身份信息
     *
     * @return 用户信息
     */
    public LoginUser getLoginUser(HttpServletRequest request) {
        String token = SecurityUtils.getToken(request);
        return getLoginUser(token);
    }

    /**
     * 获取用户身份信息
     *
     * @return 用户信息
     */
    public LoginUser getLoginUser(String token) {
        LoginUser user = null;
        try {
            if (StringUtils.isNotEmpty(token)) {
                String userkey = useRedisToken(token) ? token : JwtUtils.getUserKey(token);
                user = redisService.getCacheObject(getTokenKey(userkey), LoginUser.class);
                return user;
            }
        } catch (Exception e) {
            log.error("获取用户信息异常'{}'", e.getMessage());
        }
        return user;
    }

    /**
     * 设置用户身份信息
     */
    public void setLoginUser(LoginUser loginUser) {
        if (StringUtils.isNotNull(loginUser) && StringUtils.isNotEmpty(loginUser.getToken())) {
            refreshToken(loginUser);
        }
    }

    /**
     * 删除用户缓存信息
     */
    public void delLoginUser(String token) {
        if (StringUtils.isNotEmpty(token)) {
            String userkey = useRedisToken(token) ? token : JwtUtils.getUserKey(token);
            redisService.deleteObject(getTokenKey(userkey));
        }
    }

    /**
     * 验证令牌有效期，相差不足 120 分钟，自动刷新缓存
     *
     * @param loginUser 登录用户
     */
    public void verifyToken(LoginUser loginUser) {
        long expireTime = loginUser.getExpireTime();
        long currentTime = System.currentTimeMillis();
        if (expireTime - currentTime <= TOKEN_REFRESH_THRESHOLD_MINUTES) {
            refreshToken(loginUser);
        }
    }

    /**
     * 刷新令牌有效期
     *
     * @param loginUser 登录信息
     */
    public void refreshToken(LoginUser loginUser) {
        long expire = expireMinutes();
        loginUser.setLoginTime(System.currentTimeMillis());
        loginUser.setExpireTime(loginUser.getLoginTime() + expire * MILLIS_MINUTE);
        redisService.setCacheObject(getTokenKey(loginUser.getToken()), loginUser, expire, TimeUnit.MINUTES);
    }
}
