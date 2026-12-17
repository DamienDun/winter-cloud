package com.winter.cloud.common.security.utils;

import com.winter.cloud.common.core.constant.SecurityConstants;
import com.winter.cloud.common.core.constant.TokenConstants;
import com.winter.cloud.common.core.constant.UserConstants;
import com.winter.cloud.common.core.context.SecurityContextHolder;
import com.winter.cloud.common.core.utils.ServletUtils;
import com.winter.cloud.common.core.utils.SpringUtils;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.system.api.model.LoginUser;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import javax.servlet.http.HttpServletRequest;

/**
 * 权限获取工具类
 *
 * @author ruoyi
 */
public class SecurityUtils {
    /**
     * 获取用户ID
     */
    public static Long getUserId() {
        return SecurityContextHolder.getUserId();
    }

    /**
     * 获取用户名称
     */
    public static String getUsername() {
        return SecurityContextHolder.getUserName();
    }

    /**
     * 获取用户key
     */
    public static String getUserKey() {
        return SecurityContextHolder.getUserKey();
    }

    /**
     * 获取登录用户信息
     */
    public static LoginUser getLoginUser() {
        return SecurityContextHolder.get(SecurityConstants.LOGIN_USER, LoginUser.class);
    }

    /**
     * 获取请求token
     */
    public static String getToken() {
        return getToken(ServletUtils.getRequest());
    }

    /**
     * 根据request获取请求token
     */
    public static String getToken(HttpServletRequest request) {
        // 优先读 Nacos token.header，兼容默认 Authorization
        String token = request.getHeader(resolveTokenHeader());
        if (StringUtils.isEmpty(token)) {
            token = request.getHeader(SecurityConstants.AUTHORIZATION_HEADER);
        }
        return replaceTokenPrefix(token);
    }

    /**
     * 解析令牌请求头名称（与 Nacos token.header 一致）
     */
    public static String resolveTokenHeader() {
        try {
            Environment env = SpringUtils.getBean(Environment.class);
            String header = env.getProperty("token.header");
            if (StringUtils.isNotEmpty(header)) {
                return header;
            }
        } catch (Exception ignored) {
            // 非 Spring 上下文或未就绪时回退常量
        }
        return SecurityConstants.AUTHORIZATION_HEADER;
    }

    /**
     * 裁剪token前缀。
     * 兼容 PREFIX 为 {@code "Bearer "} 或历史 jar 中的 {@code "Bearer"}，并 trim，
     * 避免 Redis key 变成 {@code login_tokens: uuid}（多一个空格）导致查不到用户。
     */
    public static String replaceTokenPrefix(String token) {
        if (StringUtils.isEmpty(token)) {
            return token;
        }
        if (token.startsWith(TokenConstants.PREFIX)) {
            token = token.substring(TokenConstants.PREFIX.length());
        } else if (StringUtils.startsWithIgnoreCase(token, "Bearer")) {
            token = token.substring(6);
        }
        return token.trim();
    }

    /**
     * 是否为管理员
     *
     * @return 结果
     */
    public static boolean isAdmin() {
        return isAdmin(getUserId());
    }

    /**
     * 是否为管理员
     *
     * @param userId 用户ID
     * @return 结果
     */
    public static boolean isAdmin(Long userId) {
        return UserConstants.isAdmin(userId);
    }

    /**
     * 生成BCryptPasswordEncoder密码
     *
     * @param password 密码
     * @return 加密字符串
     */
    public static String encryptPassword(String password) {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        return passwordEncoder.encode(password);
    }

    /**
     * 判断密码是否相同
     *
     * @param rawPassword     真实密码
     * @param encodedPassword 加密后字符
     * @return 结果
     */
    public static boolean matchesPassword(String rawPassword, String encodedPassword) {
        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
        return passwordEncoder.matches(rawPassword, encodedPassword);
    }
}
