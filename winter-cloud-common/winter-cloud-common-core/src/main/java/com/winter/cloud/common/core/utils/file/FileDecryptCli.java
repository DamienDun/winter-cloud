package com.winter.cloud.common.core.utils.file;

import com.winter.cloud.common.core.config.WinterConfig;
import com.winter.cloud.common.core.exception.ServiceException;
import com.winter.cloud.common.core.utils.StringUtils;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/**
 * File decrypt client (calls sec-server). Config: winter.fileDecryptUrl.
 * <p>OkHttp 3.x API (same as MinIO). returnFlag=2 means no decrypt needed, return original stream.
 */
@ConfigurationProperties(prefix = WinterConfig.PREFIX)
public class FileDecryptCli {

    private static final Logger log = LoggerFactory.getLogger(FileDecryptCli.class);

    private static final MediaType OCTET_STREAM = MediaType.parse("application/octet-stream");

    private static final OkHttpClient HTTP_CLIENT = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(120, TimeUnit.SECONDS)
            .writeTimeout(120, TimeUnit.SECONDS)
            .build();

    /** winter.fileDecryptUrl */
    private String fileDecryptUrl;

    public String getFileDecryptUrl() {
        return fileDecryptUrl;
    }

    public void setFileDecryptUrl(String fileDecryptUrl) {
        this.fileDecryptUrl = fileDecryptUrl;
    }

    /**
     * Decrypt uploaded file.
     *
     * @return decrypted stream; when returnFlag=2, original file stream
     */
    public InputStream decrypt(MultipartFile file) {
        if (StringUtils.isEmpty(fileDecryptUrl)) {
            throw new ServiceException("winter.fileDecryptUrl is not configured");
        }
        try {
            byte[] fileBytes = file.getBytes();
            RequestBody body = RequestBody.create(OCTET_STREAM, fileBytes);
            Request request = new Request.Builder()
                    .url(fileDecryptUrl)
                    .header("method~name", "fileDecryptionRest")
                    .header("data~fileOffset", "0")
                    .header("data~counSize", String.valueOf(file.getSize()))
                    .post(body)
                    .build();
            return doDecrypt(request, file);
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("file decrypt failed", e);
            throw new ServiceException("file decrypt failed");
        }
    }

    private InputStream doDecrypt(Request request, MultipartFile file) throws Exception {
        try (Response response = HTTP_CLIENT.newCall(request).execute()) {
            String result = response.header("data~returnFlag");
            log.info("file decrypt returnFlag={}", result);
            if ("1".equals(result)) {
                throw new ServiceException("file decrypt failed");
            }
            if ("2".equals(result)) {
                return file.getInputStream();
            }
            ResponseBody responseBody = response.body();
            if (responseBody == null) {
                throw new ServiceException("file decrypt failed");
            }
            return new ByteArrayInputStream(responseBody.bytes());
        }
    }
}
