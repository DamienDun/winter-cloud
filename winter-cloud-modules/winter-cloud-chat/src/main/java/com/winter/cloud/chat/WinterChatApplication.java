package com.winter.cloud.chat;

import com.winter.cloud.common.security.annotation.EnableWinterFeignClients;
import com.winter.cloud.common.security.config.ApplicationConfig;
import com.winter.cloud.common.security.feign.FeignAutoConfiguration;
import com.winter.cloud.common.swagger.annotation.ApiGroup;
import com.winter.cloud.common.swagger.annotation.EnableWinterSwagger;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * 即时通讯服务（私聊 / 群聊 / 客服）
 */
@EnableWinterSwagger(
        title = "WINTER微服务即时通讯接口文档",
        description = "私聊、群聊与客服坐席",
        authorName = "WinterCloud",
        groups = {
                @ApiGroup(groupName = "即时通讯", packages = {"com.winter.cloud.chat.controller"}),
        })
@EnableAspectJAutoProxy(exposeProxy = true)
@EnableAsync
@EnableScheduling
@Import({ApplicationConfig.class, FeignAutoConfiguration.class})
@MapperScan("com.winter.cloud.chat.mapper")
@EnableWinterFeignClients
@SpringBootApplication
public class WinterChatApplication {
    public static void main(String[] args) {
        SpringApplication.run(WinterChatApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  即时通讯模块启动成功   ლ(´ڡ`ლ)ﾞ");
    }
}
