package com.winter.cloud.common.export.handler;

import com.winter.cloud.common.core.utils.poi.ExcelDataProvider;

/**
 * 业务导出处理器：公共组件只负责任务与写文件，业务实现查询与列定义。
 *
 * @param <Q> 查询条件类型
 * @param <T> Excel 行实体（带 @Excel 注解）
 */
public interface ExportHandler<Q, T> {

    /** 业务类型唯一标识，如 userExport */
    String bizType();

    /** 导出行 Class，供 ExcelUtil 解析表头 */
    Class<T> excelClass();

    /** Sheet 名 */
    default String sheetName(Q query) {
        return "数据";
    }

    /** 下载文件名（可不带后缀，组件会补 .xlsx） */
    default String fileName(Q query) {
        return bizType();
    }

    /**
     * 预估总行数，用于同步/异步分流；返回 null 表示未知，默认走异步或按配置。
     */
    default Long estimateCount(Q query) {
        return null;
    }

    /** 分页取数提供者，pageNum 从 1 开始 */
    ExcelDataProvider<T> dataProvider(Q query);
}
