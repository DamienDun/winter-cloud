package com.winter.cloud.common.core.utils.poi;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.winter.cloud.common.core.annotation.Excel;
import com.winter.cloud.common.core.exception.UtilException;
import com.winter.cloud.common.core.utils.poi.ExcelFieldResolver.FieldMeta;

import java.io.Closeable;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * EasyExcel 流式多 Sheet 导出：复用 {@link Excel} 注解做表头与字典/日期转换，边查边写。
 */
public class EasyExcelStreamingExporter implements Closeable {
    /**
     * xlsx 单 Sheet 安全上限（预留表头）
     */
    private static final int SHEET_MAX_DATA_ROWS = 1_000_000;

    /**
     * 单次导出内的字典单元格缓存：同一次 begin~close 复用，避免逐格走 Redis；
     * 每次新导出都会重新转换，与字典刷新天然同步。
     */
    private final Map<String, String> dictCellCache = new HashMap<>();

    private final ExcelWriter excelWriter;

    private int nextSheetNo;

    private EasyExcelStreamingExporter(ExcelWriter excelWriter) {
        this.excelWriter = excelWriter;
        this.nextSheetNo = 0;
    }

    public static EasyExcelStreamingExporter begin(OutputStream out) {
        if (out == null) {
            throw new UtilException("导出输出流不能为空");
        }
        // 注册与旧版 POI 对齐的表头/数据单元格样式
        return new EasyExcelStreamingExporter(EasyExcel.write(out)
                .registerWriteHandler(EasyExcelWriteStyles.poiCompatibleStyleStrategy())
                .build());
    }

    /**
     * 打开一个 Sheet：按 @Excel 生成动态表头
     */
    public SheetContext openSheet(String sheetName, Class<?> dataClass) {
        return openSheet(sheetName, dataClass, null, null, null);
    }

    /**
     * 打开 Sheet，支持列过滤与标题行
     */
    public SheetContext openSheet(String sheetName, Class<?> dataClass, String title, String[] includeFields,
                                  String[] excludeFields) {
        List<FieldMeta> metas = ExcelFieldResolver.resolveExportFields(dataClass, includeFields, excludeFields);
        List<List<String>> head = ExcelFieldResolver.buildHead(metas, title);
        WriteSheet writeSheet = EasyExcel.writerSheet(nextSheetNo++, sheetName)
                .head(head)
                .registerWriteHandler(EasyExcelWriteStyles.sheetSetupHandler(metas, title))
                .build();
        return new SheetContext(sheetName, metas, writeSheet);
    }

    /**
     * 追加一批行；超过单 Sheet 行上限时自动拆到 sheetName1、sheetName2...
     */
    public void appendRows(SheetContext ctx, List<?> rows) {
        if (ctx == null || rows == null || rows.isEmpty()) {
            return;
        }
        int from = 0;
        while (from < rows.size()) {
            int remain = SHEET_MAX_DATA_ROWS - ctx.dataRowCount;
            if (remain <= 0) {
                ctx.sheetOrdinal++;
                String nextName = ctx.baseSheetName + ctx.sheetOrdinal;
                List<List<String>> head = ExcelFieldResolver.buildHead(ctx.metas, null);
                ctx.writeSheet = EasyExcel.writerSheet(nextSheetNo++, nextName)
                        .head(head)
                        .registerWriteHandler(EasyExcelWriteStyles.sheetSetupHandler(ctx.metas, null))
                        .build();
                ctx.dataRowCount = 0;
                remain = SHEET_MAX_DATA_ROWS;
            }
            int to = Math.min(from + remain, rows.size());
            List<List<Object>> data = new ArrayList<>(to - from);
            for (int i = from; i < to; i++) {
                data.add(ExcelFieldResolver.toExportRow(ctx.metas, rows.get(i), dictCellCache));
            }
            excelWriter.write(data, ctx.writeSheet);
            ctx.dataRowCount += (to - from);
            from = to;
        }
    }

    @Override
    public void close() {
        if (excelWriter != null) {
            excelWriter.finish();
        }
    }

    /**
     * 单个 Sheet 的写入上下文（可跨批次 append）
     */
    public static final class SheetContext {
        private final String baseSheetName;

        private final List<FieldMeta> metas;

        private WriteSheet writeSheet;

        private int sheetOrdinal;

        private int dataRowCount;

        private SheetContext(String baseSheetName, List<FieldMeta> metas, WriteSheet writeSheet) {
            this.baseSheetName = baseSheetName;
            this.metas = metas;
            this.writeSheet = writeSheet;
            this.sheetOrdinal = 0;
            this.dataRowCount = 0;
        }
    }
}
