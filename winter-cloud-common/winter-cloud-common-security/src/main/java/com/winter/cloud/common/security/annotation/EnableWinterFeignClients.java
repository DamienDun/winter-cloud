package com.winter.cloud.common.security.annotation;

import org.springframework.core.annotation.AliasFor;

import java.lang.annotation.*;

/**
 * 自定义 Feign 注解：默认扫描 com.winter 下全部 @FeignClient
 *
 * @author winter
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@org.springframework.cloud.openfeign.EnableFeignClients
public @interface EnableWinterFeignClients {
    @AliasFor(annotation = org.springframework.cloud.openfeign.EnableFeignClients.class, attribute = "value")
    String[] value() default {};

    @AliasFor(annotation = org.springframework.cloud.openfeign.EnableFeignClients.class, attribute = "basePackages")
    String[] basePackages() default {"com.winter"};

    @AliasFor(annotation = org.springframework.cloud.openfeign.EnableFeignClients.class, attribute = "basePackageClasses")
    Class<?>[] basePackageClasses() default {};

    @AliasFor(annotation = org.springframework.cloud.openfeign.EnableFeignClients.class, attribute = "defaultConfiguration")
    Class<?>[] defaultConfiguration() default {};

    @AliasFor(annotation = org.springframework.cloud.openfeign.EnableFeignClients.class, attribute = "clients")
    Class<?>[] clients() default {};
}
