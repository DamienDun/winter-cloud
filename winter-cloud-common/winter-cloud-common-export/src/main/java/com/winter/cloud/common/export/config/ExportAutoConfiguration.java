package com.winter.cloud.common.export.config;

import com.winter.cloud.common.core.config.WinterConfig;
import com.winter.cloud.common.export.handler.ExportHandler;
import com.winter.cloud.common.export.service.ExportFacade;
import com.winter.cloud.common.export.service.ExportFileCleanupScheduler;
import com.winter.cloud.common.export.service.ExportFileService;
import com.winter.cloud.common.export.store.ExportObjectStore;
import com.winter.cloud.common.export.store.ExportTaskStore;
import com.winter.cloud.common.export.store.LocalExportObjectStore;
import com.winter.cloud.common.export.store.RedisExportTaskStore;
import com.winter.cloud.common.redis.service.RedisService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.Collections;
import java.util.List;

/**
 * 导出组件自动配置：依赖 Redis；异步结果默认上传文件服务以支持多节点下载。
 */
@Configuration
@ConditionalOnClass(RedisService.class)
@ConditionalOnProperty(prefix = "winter.export", name = "enabled", havingValue = "true", matchIfMissing = true)
@EnableConfigurationProperties(ExportProperties.class)
public class ExportAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ExportTaskStore exportTaskStore(RedisService redisService, ExportProperties properties) {
        return new RedisExportTaskStore(redisService, properties);
    }

    /** 本地兜底；若 Remote/FileModule 已注册 ExportObjectStore 则跳过 */
    @Bean
    @ConditionalOnMissingBean(ExportObjectStore.class)
    public ExportObjectStore exportObjectStore() {
        return new LocalExportObjectStore();
    }

    @Bean
    @ConditionalOnMissingBean
    public ExportFileService exportFileService(ExportProperties properties,
                                               ExportObjectStore exportObjectStore,
                                               WinterConfig winterConfig) {
        ExportFileService service = new ExportFileService(properties, exportObjectStore, winterConfig);
        service.ensureDir();
        return service;
    }

    @Bean(name = "exportTaskExecutor")
    @ConditionalOnMissingBean(name = "exportTaskExecutor")
    public TaskExecutor exportTaskExecutor(ExportProperties properties) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(Math.max(1, properties.getPoolCoreSize()));
        executor.setMaxPoolSize(Math.max(executor.getCorePoolSize(), properties.getPoolMaxSize()));
        executor.setQueueCapacity(Math.max(1, properties.getPoolQueueCapacity()));
        executor.setThreadNamePrefix("export-async-");
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(60);
        executor.initialize();
        return executor;
    }

    @Bean
    @ConditionalOnMissingBean
    public ExportFacade exportFacade(ExportProperties properties,
                                     ExportTaskStore exportTaskStore,
                                     ExportFileService exportFileService,
                                     @Qualifier("exportTaskExecutor") TaskExecutor exportTaskExecutor,
                                     List<ExportHandler> handlers) {
        return new ExportFacade(properties, exportTaskStore, exportFileService, exportTaskExecutor,
                handlers == null ? Collections.emptyList() : handlers);
    }

    @Configuration
    @EnableScheduling
    @ConditionalOnProperty(prefix = "winter.export", name = "cleanup-enabled", havingValue = "true", matchIfMissing = true)
    static class ExportCleanupConfiguration {

        @Bean
        @ConditionalOnMissingBean
        public ExportFileCleanupScheduler exportFileCleanupScheduler(ExportFileService exportFileService,
                                                                     ExportProperties properties) {
            return new ExportFileCleanupScheduler(exportFileService, properties);
        }
    }
}
