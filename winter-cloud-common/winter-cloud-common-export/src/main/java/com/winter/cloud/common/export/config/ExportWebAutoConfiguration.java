package com.winter.cloud.common.export.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.winter.cloud.common.export.service.ExportFacade;
import com.winter.cloud.common.export.web.CommonExportAsyncController;
import com.winter.cloud.common.security.utils.SecurityUtils;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 注册公共异步导出 Controller（仅 Servlet Web 应用）。
 */
@Configuration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({SecurityUtils.class, ObjectMapper.class})
@ConditionalOnProperty(prefix = "winter.export", name = "enabled", havingValue = "true", matchIfMissing = true)
@AutoConfigureAfter(ExportAutoConfiguration.class)
public class ExportWebAutoConfiguration {

    @Bean
    @ConditionalOnBean(ExportFacade.class)
    @ConditionalOnMissingBean(CommonExportAsyncController.class)
    public CommonExportAsyncController commonExportAsyncController(ExportFacade exportFacade, ObjectMapper objectMapper) {
        return new CommonExportAsyncController(exportFacade, objectMapper);
    }
}
