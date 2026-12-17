package com.winter.cloud.common.security.feign;

import com.winter.cloud.common.core.constant.SecurityConstants;
import com.winter.cloud.common.core.utils.ServletUtils;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.core.utils.ip.IpUtils;
import com.winter.cloud.common.security.utils.SecurityUtils;
import feign.RequestInterceptor;
import feign.RequestTemplate;

import javax.servlet.http.HttpServletRequest;
import java.util.Map;

/**
 * feign 请求拦截器（由 {@link FeignAutoConfiguration} 注册，勿再加 @Component，避免重复 Bean）
 *
 * @author ruoyi
 */
public class FeignRequestInterceptor implements RequestInterceptor {
    @Override
    public void apply(RequestTemplate requestTemplate) {
        HttpServletRequest httpServletRequest = ServletUtils.getRequest();
        if (StringUtils.isNotNull(httpServletRequest)) {
            Map<String, String> headers = ServletUtils.getHeaders(httpServletRequest);
            // 传递用户信息请求头，防止丢失
            String userId = headers.get(SecurityConstants.DETAILS_USER_ID);
            if (StringUtils.isNotEmpty(userId)) {
                requestTemplate.header(SecurityConstants.DETAILS_USER_ID, userId);
            }
            String userKey = headers.get(SecurityConstants.USER_KEY);
            if (StringUtils.isNotEmpty(userKey)) {
                requestTemplate.header(SecurityConstants.USER_KEY, userKey);
            }
            String userName = headers.get(SecurityConstants.DETAILS_USERNAME);
            if (StringUtils.isNotEmpty(userName)) {
                requestTemplate.header(SecurityConstants.DETAILS_USERNAME, userName);
            }
            // 透传业务令牌头（与 Nacos token.header 一致，如 svolt-portal-auth）
            String tokenHeader = SecurityUtils.resolveTokenHeader();
            String authentication = headers.get(tokenHeader);
            if (StringUtils.isEmpty(authentication)) {
                authentication = headers.get(SecurityConstants.AUTHORIZATION_HEADER);
            }
            if (StringUtils.isNotEmpty(authentication)) {
                requestTemplate.header(tokenHeader, authentication);
            }

            // 配置客户端IP
            requestTemplate.header("X-Forwarded-For", IpUtils.getIpAddr());
        }
    }
}
