package com.winter.cloud.common.core.utils.poi;

import java.util.List;

/**
 * Excel 流式导出数据提供者。
 * <p>
 * 由调用方按页查询，避免一次性将全量数据加载到内存。
 * </p>
 *
 * @param <T> 导出行类型
 */
@FunctionalInterface
public interface ExcelDataProvider<T> {
    /**
     * 按页拉取数据
     *
     * @param pageNum  页码，从 1 开始
     * @param pageSize 每页条数
     * @return 当前页数据；返回 null 或空集合表示没有更多数据
     */
    List<T> fetch(int pageNum, int pageSize);
}
