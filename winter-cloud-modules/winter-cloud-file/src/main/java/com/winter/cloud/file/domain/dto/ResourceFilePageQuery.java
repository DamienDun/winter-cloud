package com.winter.cloud.file.domain.dto;

import com.winter.cloud.file.domain.entity.ResourceFile;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 资源文件分页查询入参（JSON Body，含 pageNum/pageSize）
 */
@Getter
@Setter
@NoArgsConstructor
public class ResourceFilePageQuery extends ResourceFile {

    private static final long serialVersionUID = 1L;

    /** 当前页 */
    private Integer pageNum = 1;

    /** 每页条数 */
    private Integer pageSize = 10;
}
