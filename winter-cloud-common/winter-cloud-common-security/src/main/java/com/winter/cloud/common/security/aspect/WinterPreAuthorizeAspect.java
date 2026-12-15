package com.winter.cloud.common.security.aspect;

import com.winter.cloud.common.core.annotation.NoPreAuthorizeLimit;
import com.winter.cloud.common.core.annotation.WinterPreAuthorize;
import com.winter.cloud.common.core.constant.Constants;
import com.winter.cloud.common.core.exception.ServiceException;
import com.winter.cloud.common.security.auth.AuthUtil;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.Objects;

/**
 * {@link WinterPreAuthorize} 鉴权切面。
 * <p>
 * 面向 DefaultController 风格：useControllerModule=true 时拼接
 * {@code getControllerModule() + ":" + hasPermi}，例如 {@code system:user:add}。
 * 常规业务接口仍优先用 {@code @RequiresPermissions}。
 */
@Aspect
@Component
public class WinterPreAuthorizeAspect {

    private static final Logger log = LoggerFactory.getLogger(WinterPreAuthorizeAspect.class);

    /** 与 DefaultController.getControllerModule 约定一致，避免 security 依赖 mybatis */
    private static final String METHOD_GET_CONTROLLER_MODULE = "getControllerModule";

    @Before("@annotation(winterPreAuthorize)")
    public void before(JoinPoint joinPoint, WinterPreAuthorize winterPreAuthorize) {
        Class<?> controllerClass = joinPoint.getTarget().getClass();
        NoPreAuthorizeLimit noPreAuthorizeLimit = controllerClass.getAnnotation(NoPreAuthorizeLimit.class);
        if (Objects.nonNull(noPreAuthorizeLimit) && noPreAuthorizeLimit.allMethod()) {
            return;
        }

        String permission = winterPreAuthorize.hasPermi();
        if (winterPreAuthorize.useControllerModule()) {
            permission = resolveModulePermission(joinPoint, controllerClass, winterPreAuthorize.hasPermi());
        }

        if (!AuthUtil.hasPermi(permission)) {
            throw new ServiceException(winterPreAuthorize.errorMsg());
        }
    }

    /**
     * 反射取模块前缀并与权限后缀拼接。
     */
    private String resolveModulePermission(JoinPoint joinPoint, Class<?> controllerClass, String hasPermi) {
        try {
            Method getControllerModule = controllerClass.getMethod(METHOD_GET_CONTROLLER_MODULE);
            String prefix = String.valueOf(getControllerModule.invoke(joinPoint.getTarget())).trim();
            if (prefix.endsWith(Constants.COLON)) {
                prefix = prefix.substring(0, prefix.length() - 1);
            }
            return prefix + Constants.COLON + hasPermi;
        } catch (Exception e) {
            log.error("前置权限校验拼接模块异常: {}", e.getMessage());
            return hasPermi;
        }
    }
}
