package com.winter.cloud.gen;

import com.winter.cloud.common.security.annotation.EnableCustomConfig;
import com.winter.cloud.common.security.annotation.EnableWinterFeignClients;
import com.winter.cloud.common.swagger.annotation.ApiGroup;
import com.winter.cloud.common.swagger.annotation.EnableWinterSwagger;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 代码生成
 *
 * @author winter
 */
@EnableWinterSwagger(
        title = "WINTER微服务代码生成接口文档",
        description = "WINTER微服务代码生成接口文档",
        authorName = "WinterCloud",
        groups = {
                @ApiGroup(groupName = "代码生成模块", packages = {"com.winter.cloud.gen.controller"}),
        })
@EnableCustomConfig
@EnableWinterFeignClients
@SpringBootApplication
public class WinterGenApplication {
    public static void main(String[] args) {
        SpringApplication.run(WinterGenApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  代码生成模块启动成功   ლ(´ڡ`ლ)ﾞ  \n" +
                " __        _____ _   _ _____ _____ ____  \n" +
                " \\ \\      / /_ _| \\ | |_   _| ____|  _ \\ \n" +
                "  \\ \\ /\\ / / | ||  \\| | | | |  _| | |_) |\n" +
                "   \\ V  V /  | || |\\  | | | | |___|  _ < \n" +
                "    \\_/\\_/  |___|_| \\_| |_| |_____|_| \\_\\");
    }
}
