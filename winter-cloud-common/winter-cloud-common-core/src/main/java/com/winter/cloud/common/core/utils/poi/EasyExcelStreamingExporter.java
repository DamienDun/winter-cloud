package com.winter.cloud.common.core.utils.poi;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.ExcelWriter;
import com.alibaba.excel.write.metadata.WriteSheet;
import com.winter.cloud.common.core.annotation.Excel;
import com.winter.cloud.common.core.annotation.Excel.Type;
import com.winter.cloud.common.core.annotation.Excels;
import com.winter.cloud.common.core.exception.UtilException;
import com.winter.cloud.common.core.text.Convert;
import com.winter.cloud.common.core.utils.DateUtils;
import com.winter.cloud.common.core.utils.StringUtils;

import java.io.Closeable;
import java.io.OutputStream;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * EasyExcel 流式多 Sheet 导出：复用 {@link Excel} 注解做表头与字典/日期转换，边查边写。
 */
public class EasyExcelStreamingExporter implements Closeable {

    /** xlsx 单 Sheet 安全上限（预留表头） */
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
        return new EasyExcelStreamingExporter(EasyExcel.write(out).build());
    }

    /**
     * 打开一个 Sheet：按 @Excel 生成动态表头，并预热字典/表达式转换表
     */
    public SheetContext openSheet(String sheetName, Class<?> dataClass) {
        List<FieldMeta> metas = resolveFieldMetas(dataClass);
        List<List<String>> head = metas.stream()
                .map(m -> Collections.singletonList(m.excel.name()))
                .collect(Collectors.toList());
        WriteSheet writeSheet = EasyExcel.writerSheet(nextSheetNo++, sheetName).head(head).build();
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
                List<List<String>> head = ctx.metas.stream()
                        .map(m -> Collections.singletonList(m.excel.name()))
                        .collect(Collectors.toList());
                ctx.writeSheet = EasyExcel.writerSheet(nextSheetNo++, nextName).head(head).build();
                ctx.dataRowCount = 0;
                remain = SHEET_MAX_DATA_ROWS;
            }
            int to = Math.min(from + remain, rows.size());
            List<List<Object>> data = new ArrayList<>(to - from);
            for (int i = from; i < to; i++) {
                data.add(toRow(ctx.metas, rows.get(i)));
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

    private List<Object> toRow(List<FieldMeta> metas, Object vo) {
        List<Object> row = new ArrayList<>(metas.size());
        for (FieldMeta meta : metas) {
            row.add(formatCellValue(meta, vo));
        }
        return row;
    }

    private Object formatCellValue(FieldMeta meta, Object vo) {
        try {
            Object value = meta.field.get(vo);
            if (meta.targetAttrs != null) {
                for (String name : meta.targetAttrs) {
                    value = getNestedValue(value, name);
                }
            }
            if (value == null) {
                return meta.defaultValue;
            }
            switch (meta.convertType) {
                case DATE:
                    return parseDateToStr(meta.dateFormat, value);
                case EXP:
                    String expKey = Convert.toStr(value);
                    return meta.expMap.getOrDefault(expKey, expKey);
                case DICT:
                    return resolveDictLabel(meta.dictType, Convert.toStr(value), meta.separator);
                case DECIMAL:
                    return ((BigDecimal) value).setScale(meta.scale, meta.roundingModeInt).doubleValue();
                case PLAIN:
                default:
                    String text = Convert.toStr(value);
                    return meta.suffix == null ? text : text + meta.suffix;
            }
        } catch (Exception e) {
            return null;
        }
    }

    private String resolveDictLabel(String dictType, String value, String separator) {
        if (StringUtils.isEmpty(dictType) || value == null) {
            return value;
        }
        String cacheKey = dictType + '\0' + separator + '\0' + value;
        return dictCellCache.computeIfAbsent(cacheKey, k -> ExcelUtil.convertDictByExp(value, dictType, separator));
    }

    private static Object getNestedValue(Object o, String name) throws Exception {
        if (o == null || StringUtils.isEmpty(name)) {
            return o;
        }
        Field field = o.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(o);
    }

    private static String parseDateToStr(String dateFormat, Object val) {
        if (val instanceof Date) {
            return DateUtils.parseDateToStr(dateFormat, (Date) val);
        }
        if (val instanceof LocalDateTime) {
            return DateUtils.parseDateToStr(dateFormat, DateUtils.toDate((LocalDateTime) val));
        }
        if (val instanceof LocalDate) {
            return DateUtils.parseDateToStr(dateFormat, DateUtils.toDate((LocalDate) val));
        }
        return val == null ? "" : val.toString();
    }

    private List<FieldMeta> resolveFieldMetas(Class<?> clazz) {
        List<Field> tempFields = new ArrayList<>();
        if (clazz.getSuperclass() != null) {
            tempFields.addAll(Arrays.asList(clazz.getSuperclass().getDeclaredFields()));
        }
        tempFields.addAll(Arrays.asList(clazz.getDeclaredFields()));

        List<FieldMeta> metas = new ArrayList<>();
        for (Field field : tempFields) {
            if (Collection.class.isAssignableFrom(field.getType())) {
                continue;
            }
            if (field.isAnnotationPresent(Excel.class)) {
                Excel attr = field.getAnnotation(Excel.class);
                if (attr != null && attr.isExport() && (attr.type() == Type.ALL || attr.type() == Type.EXPORT)) {
                    field.setAccessible(true);
                    metas.add(FieldMeta.from(field, attr));
                }
            } else if (field.isAnnotationPresent(Excels.class)) {
                Excel[] attrs = field.getAnnotation(Excels.class).value();
                for (Excel attr : attrs) {
                    if (attr != null && attr.isExport() && (attr.type() == Type.ALL || attr.type() == Type.EXPORT)) {
                        field.setAccessible(true);
                        metas.add(FieldMeta.from(field, attr));
                    }
                }
            }
        }
        metas.sort(Comparator.comparingInt(m -> m.excel.sort()));
        return metas;
    }

    private static Map<String, String> buildExpMap(String readConverterExp) {
        Map<String, String> map = new HashMap<>();
        if (StringUtils.isEmpty(readConverterExp)) {
            return map;
        }
        for (String item : readConverterExp.split(",")) {
            String[] arr = item.split("=", 2);
            if (arr.length == 2) {
                map.put(arr[0], arr[1]);
            }
        }
        return map;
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

    private enum ConvertType {
        DATE, EXP, DICT, DECIMAL, PLAIN
    }

    private static final class FieldMeta {
        private final Field field;
        private final Excel excel;
        private final ConvertType convertType;
        private final String[] targetAttrs;
        private final String dateFormat;
        private final Map<String, String> expMap;
        private final String dictType;
        private final String separator;
        private final int scale;
        /** {@link Excel#roundingMode()} 返回 BigDecimal 常量 int */
        private final int roundingModeInt;
        private final String defaultValue;
        private final String suffix;

        private FieldMeta(Field field, Excel excel, ConvertType convertType, String[] targetAttrs,
                          String dateFormat, Map<String, String> expMap, String dictType,
                          String separator, int scale, int roundingModeInt,
                          String defaultValue, String suffix) {
            this.field = Objects.requireNonNull(field);
            this.excel = Objects.requireNonNull(excel);
            this.convertType = convertType;
            this.targetAttrs = targetAttrs;
            this.dateFormat = dateFormat;
            this.expMap = expMap;
            this.dictType = dictType;
            this.separator = separator;
            this.scale = scale;
            this.roundingModeInt = roundingModeInt;
            this.defaultValue = defaultValue;
            this.suffix = suffix;
        }

        private static FieldMeta from(Field field, Excel attr) {
            String[] targetAttrs = null;
            if (StringUtils.isNotEmpty(attr.targetAttr())) {
                targetAttrs = attr.targetAttr().contains(".")
                        ? attr.targetAttr().split("[.]")
                        : new String[]{attr.targetAttr()};
            }
            ConvertType type = ConvertType.PLAIN;
            String dateFormat = attr.dateFormat();
            Map<String, String> expMap = Collections.emptyMap();
            String dictType = null;
            if (StringUtils.isNotEmpty(dateFormat)) {
                type = ConvertType.DATE;
            } else if (StringUtils.isNotEmpty(attr.readConverterExp())) {
                type = ConvertType.EXP;
                expMap = buildExpMap(attr.readConverterExp());
            } else if (StringUtils.isNotEmpty(attr.dictType())) {
                type = ConvertType.DICT;
                dictType = attr.dictType();
            } else if (BigDecimal.class.isAssignableFrom(field.getType()) && attr.scale() != -1) {
                type = ConvertType.DECIMAL;
            }
            String defaultValue = StringUtils.isNotEmpty(attr.defaultValue()) ? attr.defaultValue() : null;
            String suffix = StringUtils.isNotEmpty(attr.suffix()) ? attr.suffix() : null;
            return new FieldMeta(field, attr, type, targetAttrs, dateFormat, expMap, dictType,
                    attr.separator(), attr.scale(), attr.roundingMode(), defaultValue, suffix);
        }
    }
}
