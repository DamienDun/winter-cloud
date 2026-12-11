package com.winter.cloud.common.export.handler;

import com.winter.cloud.common.core.utils.poi.EasyExcelStreamingExporter;
import com.winter.cloud.common.core.utils.poi.ExcelDataProvider;
import com.winter.cloud.common.export.domain.ExportProgressReporter;

import java.io.OutputStream;
import java.util.List;

/**
 * 业务导出处理器：公共组件只负责任务与写文件，业务实现查询与列定义。
 * <p>
 * 默认 {@link #writeExcel} 按 {@link #dataProvider} 分页流式写出单 Sheet（EasyExcel）；
 * 多 Sheet 等复杂场景可覆盖 {@link #writeExcel} 自行写流。
 * </p>
 *
 * @param <Q> 查询条件类型
 * @param <T> Excel 行实体（带 @Excel 注解）
 */
public interface ExportHandler<Q, T> {

    /** 业务类型唯一标识，如 userExport；对应公共接口 POST /export/{bizType} */
    String bizType();

    /**
     * 查询条件 Class，供公共提交接口把 JSON body 反序列化。
     * 未实现时公共接口无法按类型绑定条件。
     */
    Class<Q> queryClass();

    /** 导出行 Class，供 EasyExcel 解析表头 */
    Class<T> excelClass();

    /**
     * 提交导出所需权限标识；空表示仅登录即可。
     * 进度/下载不重复鉴权，只校验任务归属当前用户。
     */
    default String permission() {
        return null;
    }

    /**
     * 操作日志标题（写入 sys_oper_log.title）；默认用 bizType。
     */
    default String logTitle() {
        return bizType();
    }

    /** Sheet 名 */
    default String sheetName(Q query) {
        return "数据";
    }

    /** 下载文件名（可不带后缀，组件会补 .xlsx） */
    default String fileName(Q query) {
        return bizType();
    }

    /**
     * 预估总行数，用于同步/异步分流与进度换算；返回 null 表示未知。
     */
    default Long estimateCount(Q query) {
        return null;
    }

    /** 分页取数提供者，pageNum 从 1 开始 */
    ExcelDataProvider<T> dataProvider(Q query);

    /**
     * 将导出内容写入输出流（xlsx），并按分批进度回调。
     * <p>
     * 写 Excel 阶段建议占用 10%~85%；上传阶段由 Facade 上报 90%，成功为 100%。
     * </p>
     *
     * @param query     查询条件
     * @param out       目标流（通常为本地 staging 文件）
     * @param progress  进度回调，可为 {@link ExportProgressReporter#NOOP}
     * @param totalRows 预估总行数（用于换算百分比），可为 null
     * @param fetchSize 每页拉取条数
     */
    default void writeExcel(Q query, OutputStream out, ExportProgressReporter progress,
                            Long totalRows, int fetchSize) throws Exception {
        ExportProgressReporter reporter = progress == null ? ExportProgressReporter.NOOP : progress;
        final int writeStart = 10;
        final int writeEnd = 85;
        reporter.report(writeStart);

        ExcelDataProvider<T> provider = dataProvider(query);
        int size = fetchSize <= 0 ? 1000 : fetchSize;
        long processed = 0L;
        int pageNum = 1;

        try (EasyExcelStreamingExporter exporter = EasyExcelStreamingExporter.begin(out)) {
            EasyExcelStreamingExporter.SheetContext sheet = exporter.openSheet(sheetName(query), excelClass());
            while (true) {
                List<T> page = provider.fetch(pageNum, size);
                if (page == null || page.isEmpty()) {
                    break;
                }
                exporter.appendRows(sheet, page);
                processed += page.size();
                reporter.report(calcWriteProgress(writeStart, writeEnd, processed, totalRows, pageNum));
                if (page.size() < size) {
                    break;
                }
                pageNum++;
            }
        }
        reporter.report(writeEnd);
    }

    /**
     * 将已处理条数映射到写 Excel 进度区间；总数未知时按批次数缓升，封顶 writeEnd-1。
     */
    static int calcWriteProgress(int writeStart, int writeEnd, long processed, Long totalRows, long pageNum) {
        if (totalRows != null && totalRows > 0L) {
            double ratio = Math.min(1.0D, (double) processed / totalRows.doubleValue());
            int progress = writeStart + (int) Math.round((writeEnd - writeStart) * ratio);
            return Math.min(writeEnd, Math.max(writeStart, progress));
        }
        int progress = writeStart + (int) Math.min(writeEnd - writeStart - 1L, pageNum * 8L);
        return Math.min(writeEnd - 1, Math.max(writeStart, progress));
    }
}
