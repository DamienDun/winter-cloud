package com.winter.cloud.common.core.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Excel import options under winter.excel.*
 */
@ConfigurationProperties(prefix = ExcelImportProperties.PREFIX)
public class ExcelImportProperties {

    public static final String PREFIX = WinterConfig.PREFIX + ".excel";

    /**
     * Whether to decrypt uploaded Excel via FileDecryptCli before import.
     * Requires winter.fileDecryptUrl when true.
     */
    private boolean importDecryptEnabled = false;

    public boolean isImportDecryptEnabled() {
        return importDecryptEnabled;
    }

    public void setImportDecryptEnabled(boolean importDecryptEnabled) {
        this.importDecryptEnabled = importDecryptEnabled;
    }
}
