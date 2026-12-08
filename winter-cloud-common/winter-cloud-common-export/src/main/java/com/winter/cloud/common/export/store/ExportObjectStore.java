package com.winter.cloud.common.export.store;

import java.io.OutputStream;
import java.nio.file.Path;

/**
 * 导出结果对象存储：上传后任意节点可下载，避免多实例本地磁盘不一致。
 */
public interface ExportObjectStore {

    /**
     * 上传本地 staging 文件，返回可跨节点访问的地址（通常为 file 模块访问 URL）。
     *
     * @param localFile          本地临时文件
     * @param downloadFileName   下载显示名（如 xxx.xlsx）
     * @return 存储地址
     */
    String upload(Path localFile, String downloadFileName);

    /**
     * 将存储文件写入输出流（不关闭 out）。
     */
    void downloadTo(String storedUrl, OutputStream out);

    /**
     * 删除已上传文件；失败仅记日志或抛业务异常由实现决定。
     */
    void delete(String storedUrl);

    /** 是否为远程对象存储（相对本地落盘） */
    default boolean isRemote() {
        return true;
    }
}
