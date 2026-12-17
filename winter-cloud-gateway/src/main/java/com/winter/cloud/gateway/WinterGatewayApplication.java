package com.winter.cloud.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;

/**
 * 网关启动程序。
 * TokenConfig / WinterConfig 由 common-core {@code WinterCoreAutoConfiguration} 自动装配。
 *
 * @author Winter
 */
@SpringBootApplication(exclude = {DataSourceAutoConfiguration.class})
public class WinterGatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(WinterGatewayApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  Winter网关启动成功   ლ(´ڡ`ლ)ﾞ  \n" +
                " __        _____ _   _ _____ _____ ____  \n" +
                " \\ \\      / /_ _| \\ | |_   _| ____|  _ \\ \n" +
                "  \\ \\ /\\ / / | ||  \\| | | | |  _| | |_) |\n" +
                "   \\ V  V /  | || |\\  | | | | |___|  _ < \n" +
                "    \\_/\\_/  |___|_| \\_| |_| |_____|_| \\_\\");
    }
}
