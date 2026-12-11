package com.winter.cloud.modules.monitor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import de.codecentric.boot.admin.server.config.EnableAdminServer;

/**
 * 监控中心
 *
 * @author ruoyi
 */
@EnableAdminServer
@SpringBootApplication
public class WinterMonitorApplication
{
    public static void main(String[] args)
    {
        SpringApplication.run(WinterMonitorApplication.class, args);
        System.out.println("(♥◠‿◠)ﾉﾞ  监控中心启动成功   ლ(´ڡ`ლ)ﾞ  \n" +
                " __        _____ _   _ _____ _____ ____  \n" +
                " \\ \\      / /_ _| \\ | |_   _| ____|  _ \\ \n" +
                "  \\ \\ /\\ / / | ||  \\| | | | |  _| | |_) |\n" +
                "   \\ V  V /  | || |\\  | | | | |___|  _ < \n" +
                "    \\_/\\_/  |___|_| \\_| |_| |_____|_| \\_\\");
    }
}
