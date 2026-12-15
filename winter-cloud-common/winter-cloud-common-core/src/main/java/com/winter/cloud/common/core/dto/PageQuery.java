package com.winter.cloud.common.core.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 基础分页查询
 *
 * @author Damien
 */
@Data
public class PageQuery implements Serializable {

    private static final long serialVersionUID = 8549733799530239561L;

    /** 当前页 */
    private int pageNum = 1;

    /** 每页条数 */
    private int pageSize = 10;

    /** 最大索引（游标分页可选） */
    private Long maxId;

    public int getPageNum() {
        return pageNum <= 0 ? 1 : pageNum;
    }

    public int getPageSize() {
        return pageSize <= 0 ? 10 : pageSize;
    }
}
