package com.winter.cloud.system.api;

import com.winter.cloud.common.core.constant.ServiceNameConstants;
import com.winter.cloud.common.core.web.domain.R;
import com.winter.cloud.system.api.domain.SysFile;
import com.winter.cloud.system.api.factory.RemoteFileFallbackFactory;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

/**
 * 文件服务
 *
 * @author ruoyi
 */
@FeignClient(contextId = "remoteFileService", value = ServiceNameConstants.FILE_SERVICE, fallbackFactory = RemoteFileFallbackFactory.class)
public interface RemoteFileService {

    /**
     * 上传文件。encrypt/module/uploadFolderPath/watermark/persistRecord 绑定 file 服务 {@code FileUploadInput}。
     */
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    R<SysFile> upload(@RequestPart(value = "file") MultipartFile file,
                      @RequestParam(value = "encrypt", required = false) Boolean encrypt,
                      @RequestParam(value = "module", required = false) String module,
                      @RequestParam(value = "uploadFolderPath", required = false) String uploadFolderPath,
                      @RequestParam(value = "watermark", required = false) Boolean watermark,
                      @RequestParam(value = "persistRecord", required = false) Boolean persistRecord);

    /**
     * 删除文件
     *
     * @param fileUrl 文件地址
     * @return 结果
     */
    @DeleteMapping(value = "/delete", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    R<Boolean> delete(@RequestParam("fileUrl") String fileUrl);
}
