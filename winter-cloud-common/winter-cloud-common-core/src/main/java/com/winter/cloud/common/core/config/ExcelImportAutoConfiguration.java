package com.winter.cloud.common.core.config;

import com.winter.cloud.common.core.utils.file.FileDecryptCli;
import com.winter.cloud.common.core.utils.poi.ExcelImportSupport;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Auto-config for Excel import decrypt support.
 */
@Configuration
@EnableConfigurationProperties({ExcelImportProperties.class, FileDecryptCli.class})
public class ExcelImportAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ExcelImportSupport excelImportSupport(ExcelImportProperties properties, FileDecryptCli fileDecryptCli) {
        return new ExcelImportSupport(properties, fileDecryptCli);
    }
}
