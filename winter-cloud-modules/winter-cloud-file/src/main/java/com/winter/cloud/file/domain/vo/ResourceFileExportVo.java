package com.winter.cloud.file.domain.vo;

import com.winter.cloud.common.core.annotation.Excel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;
import java.util.Date;

/**
 * 资源文件导出行
 */
@Getter
@Setter
@NoArgsConstructor
public class ResourceFileExportVo implements Serializable {

    private static final long serialVersionUID = 1L;

    @Excel(name = "文件名", width = 28)
    private String originName;

    @Excel(name = "类型", readConverterExp = "0=其他,1=图片,2=音频,3=视频,4=pdf,5=doc,6=excel,7=ppt,8=txt,9=html")
    private Integer fileType;

    @Excel(name = "大小", width = 12)
    private String sizeText;

    @Excel(name = "通道", width = 12)
    private String channelId;

    @Excel(name = "桶", width = 16)
    private String bucketName;

    @Excel(name = "访问地址", width = 40)
    private String path;

    @Excel(name = "MD5", width = 36)
    private String fileMd5;

    @Excel(name = "创建时间", width = 20, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date gmtCreate;

    @Excel(name = "修改时间", width = 20, dateFormat = "yyyy-MM-dd HH:mm:ss")
    private Date gmtModified;
}
