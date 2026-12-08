package com.winter.cloud.file.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.mybatis.domain.entity.DefaultBaseEntity;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 资源文件上传记录（对齐 portal ResourceFile，继承 DefaultBaseEntity）
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("fs_resource_file")
public class ResourceFile extends DefaultBaseEntity {

    private static final long serialVersionUID = 1L;

    /** 原始文件名 */
    private String originName;

    /** 文件类型;0其他;1图片;2音频;3视频;4pdf;5doc;6excel;7ppt;8txt;9html */
    private Integer fileType;

    /** 访问路径/完整URL */
    private String path;

    /** 相对对象路径 */
    private String relativePath;

    /** 文件大小(字节) */
    private Long length;

    /** 业务模块 */
    private String module;

    /** 文件MD5 */
    private String fileMd5;

    /** 申请上传次数 */
    private Integer applyUploadCount;

    /** 存储通道ID */
    private String channelId;

    /** 桶名 */
    private String bucketName;

    /**
     * 兼容旧上传响应字段 {@code url}（与 path 同义）。
     * ImageUpload / Feign SysFile 等仍读取 data.url。
     */
    public String getUrl() {
        return this.path;
    }

    /**
     * 兼容旧上传响应字段 {@code name}（优先原始文件名）。
     */
    public String getName() {
        if (StringUtils.isNotEmpty(this.originName)) {
            return this.originName;
        }
        if (StringUtils.isEmpty(this.path)) {
            return null;
        }
        String p = this.path.replace('\\', '/');
        int idx = p.lastIndexOf('/');
        return idx >= 0 ? p.substring(idx + 1) : p;
    }
}