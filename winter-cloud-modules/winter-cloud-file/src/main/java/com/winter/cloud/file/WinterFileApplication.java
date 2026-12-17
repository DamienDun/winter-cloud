package com.winter.cloud.file;

import com.winter.cloud.common.filestorage.annotation.EnableWinterStorage;
import com.winter.cloud.common.security.annotation.EnableWinterFeignClients;
import com.winter.cloud.common.swagger.annotation.ApiGroup;
import com.winter.cloud.common.swagger.annotation.EnableWinterSwagger;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 文件服务
 *
 * @author winter
 */
@EnableWinterSwagger(
        title = "WINTER微服务文件服务接口文档",
        description = "WINTER微服务文件服务接口文档",
        authorName = "WinterCloud",
        groups = {
                @ApiGroup(groupName = "文件服务模块", packages = {"com.winter.cloud.file.controller"}),
        })
@EnableWinterStorage
// Feign 拦截器 / WinterConfig 等由 common-security、common-core 自动装配
@EnableWinterFeignClients
// 仅扫描本模块；file-storage 的 Mapper 由 WinterStorageMybatisConfiguration 单独扫描
@MapperScan("com.winter.cloud.file.mapper")
@SpringBootApplication
public class WinterFileApplication {
    public static void main(String[] args) {
        SpringApplication.run(WinterFileApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  文件服务模块启动成功   ლ(´ڡ`ლ)ﾞ  \n" +
                " __        _____ _   _ _____ _____ ____  \n" +
                " \\ \\      / /_ _| \\ | |_   _| ____|  _ \\ \n" +
                "  \\ \\ /\\ / / | ||  \\| | | | |  _| | |_) |\n" +
                "   \\ V  V /  | || |\\  | | | | |___|  _ < \n" +
                "    \\_/\\_/  |___|_| \\_| |_| |_____|_| \\_\\");
    }
}
