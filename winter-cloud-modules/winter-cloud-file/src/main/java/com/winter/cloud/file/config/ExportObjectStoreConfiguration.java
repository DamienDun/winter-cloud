package com.winter.cloud.file.config;

import com.winter.cloud.common.export.config.ExportProperties;
import com.winter.cloud.common.export.store.ExportObjectStore;
import com.winter.cloud.file.export.FileModuleExportObjectStore;
import com.winter.cloud.file.service.IFileService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/**
 * file 服务优先注册对象存储实现，覆盖 common-export 的 Feign/本地默认实现。
 */
@Configuration
@ConditionalOnClass(ExportObjectStore.class)
@ConditionalOnProperty(prefix = "winter.export", name = "use-object-storage", havingValue = "true", matchIfMissing = true)
public class ExportObjectStoreConfiguration {

    @Bean
    @Primary
    @ConditionalOnBean(IFileService.class)
    public ExportObjectStore exportObjectStore(IFileService fileService, ExportProperties properties) {
        return new FileModuleExportObjectStore(fileService, properties);
    }
}
