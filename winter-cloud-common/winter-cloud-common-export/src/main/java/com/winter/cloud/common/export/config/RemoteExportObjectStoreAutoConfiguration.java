package com.winter.cloud.common.export.config;

import com.winter.cloud.common.export.store.ExportObjectStore;
import com.winter.cloud.common.export.store.RemoteFileExportObjectStore;
import com.winter.cloud.system.api.RemoteFileService;
import org.springframework.boot.autoconfigure.AutoConfigureBefore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 存在 RemoteFileService 时，导出结果走文件服务对象存储（多节点可下载）。
 */
@Configuration
@ConditionalOnClass(RemoteFileService.class)
@ConditionalOnProperty(prefix = "winter.export", name = "use-object-storage", havingValue = "true", matchIfMissing = true)
@AutoConfigureBefore(ExportAutoConfiguration.class)
public class RemoteExportObjectStoreAutoConfiguration {

    @Bean
    @ConditionalOnBean(RemoteFileService.class)
    @ConditionalOnMissingBean(ExportObjectStore.class)
    public ExportObjectStore exportObjectStore(RemoteFileService remoteFileService, ExportProperties properties) {
        return new RemoteFileExportObjectStore(remoteFileService, properties);
    }
}
