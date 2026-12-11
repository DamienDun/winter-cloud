package com.winter.cloud.common.core.utils.poi;

import com.winter.cloud.common.core.config.ExcelImportProperties;
import com.winter.cloud.common.core.exception.ServiceException;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.core.utils.file.FileDecryptCli;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

/**
 * Unified Excel import entry: optional decrypt by winter.excel.import-decrypt-enabled.
 */
public class ExcelImportSupport {

    private final ExcelImportProperties properties;

    private final FileDecryptCli fileDecryptCli;

    public ExcelImportSupport(ExcelImportProperties properties, FileDecryptCli fileDecryptCli) {
        this.properties = properties;
        this.fileDecryptCli = fileDecryptCli;
    }

    /**
     * Open import stream. Decrypts when enabled and winter.fileDecryptUrl is set.
     */
    public InputStream open(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new ServiceException("import file is empty");
        }
        if (properties != null && properties.isImportDecryptEnabled()) {
            if (fileDecryptCli == null || StringUtils.isEmpty(fileDecryptCli.getFileDecryptUrl())) {
                throw new ServiceException("Excel import decrypt is enabled but winter.fileDecryptUrl is empty");
            }
            return fileDecryptCli.decrypt(file);
        }
        return file.getInputStream();
    }
}
