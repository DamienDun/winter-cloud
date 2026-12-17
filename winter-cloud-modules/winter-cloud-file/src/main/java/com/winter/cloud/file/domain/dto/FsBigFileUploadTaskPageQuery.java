package com.winter.cloud.file.domain.dto;

import com.winter.cloud.common.filestorage.domain.FsBigFileUploadTask;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 大文件上传任务分页查询入参（JSON Body，含 pageNum/pageSize）
 */
@Getter
@Setter
@NoArgsConstructor
public class FsBigFileUploadTaskPageQuery extends FsBigFileUploadTask {

    private static final long serialVersionUID = 1L;

    /** 当前页 */
    private Integer pageNum = 1;

    /** 每页条数 */
    private Integer pageSize = 10;
}
