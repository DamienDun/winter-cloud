package com.winter.cloud.common.core.utils.poi;

import com.winter.cloud.common.core.annotation.Excel;
import com.winter.cloud.common.core.annotation.Excel.Type;
import com.winter.cloud.common.core.annotation.Excels;
import com.winter.cloud.common.core.text.Convert;
import com.winter.cloud.common.core.utils.DateUtils;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.core.utils.reflect.ReflectUtils;
import org.apache.commons.lang3.ArrayUtils;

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

/**
 * 解析 {@link Excel}/{@link Excels} 注解，供 EasyExcel 导出/导入共用。
 */
public final class ExcelFieldResolver {
    private ExcelFieldResolver() {
    }

    /**
     * 解析导出行字段（ALL/EXPORT，且 isExport=true）
     */
    public static List<FieldMeta> resolveExportFields(Class<?> clazz, String[] includeFields, String[] excludeFields) {
        return resolveFields(clazz, Type.EXPORT, true, includeFields, excludeFields);
    }

    /**
     * 解析导入字段（ALL/IMPORT）
     */
    public static List<FieldMeta> resolveImportFields(Class<?> clazz, String[] includeFields, String[] excludeFields) {
        return resolveFields(clazz, Type.IMPORT, false, includeFields, excludeFields);
    }

    /**
     * 按注解生成 EasyExcel 动态表头；title 非空时作为多级表头第一行并自动合并
     */
    public static List<List<String>> buildHead(List<FieldMeta> metas, String title) {
        boolean hasTitle = StringUtils.isNotEmpty(title);
        List<List<String>> head = new ArrayList<>(metas.size());
        for (FieldMeta meta : metas) {
            if (hasTitle) {
                head.add(Arrays.asList(title, meta.excel.name()));
            } else {
                head.add(Collections.singletonList(meta.excel.name()));
            }
        }
        return head;
    }

    /**
     * 导出单元格格式化（字典走 dictCellCache，同一次导出内复用）
     */
    public static Object formatExportValue(FieldMeta meta, Object vo, Map<String, String> dictCellCache) {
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
                    return resolveDictLabel(meta.dictType, Convert.toStr(value), meta.separator, dictCellCache);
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

    /**
     * 将一行 VO 转为 EasyExcel 行数据
     */
    public static List<Object> toExportRow(List<FieldMeta> metas, Object vo, Map<String, String> dictCellCache) {
        List<Object> row = new ArrayList<>(metas.size());
        for (FieldMeta meta : metas) {
            row.add(formatExportValue(meta, vo, dictCellCache));
        }
        return row;
    }

    /**
     * 导入：把单元格原始值反解并写入实体（支持 targetAttr 嵌套属性）
     */
    public static void applyImportValue(Object entity, FieldMeta meta, Object raw) {
        if (entity == null || meta == null) {
            return;
        }
        Object val = raw;
        // 先做表达式/字典反向，再按字段类型转换
        if (StringUtils.isNotEmpty(meta.excel.readConverterExp())) {
            val = ExcelConvertUtils.reverseByExp(Convert.toStr(val), meta.excel.readConverterExp(), meta.separator);
        } else if (StringUtils.isNotEmpty(meta.dictType)) {
            val = ExcelConvertUtils.reverseDictByExp(Convert.toStr(val), meta.dictType, meta.separator);
        }
        // 去掉导出时追加的后缀
        if (meta.suffix != null && val != null) {
            String s = Convert.toStr(val);
            if (s != null && s.endsWith(meta.suffix)) {
                val = s.substring(0, s.length() - meta.suffix.length());
            }
        }
        val = convertToFieldType(meta.field.getType(), val, meta);
        String propertyName = meta.field.getName();
        if (StringUtils.isNotEmpty(meta.excel.targetAttr())) {
            propertyName = meta.field.getName() + "." + meta.excel.targetAttr();
        }
        ReflectUtils.invokeSetter(entity, propertyName, val);
    }

    private static List<FieldMeta> resolveFields(Class<?> clazz, Type type, boolean requireExportFlag,
                                                 String[] includeFields, String[] excludeFields) {
        List<Field> tempFields = new ArrayList<>();
        if (clazz.getSuperclass() != null) {
            tempFields.addAll(Arrays.asList(clazz.getSuperclass().getDeclaredFields()));
        }
        tempFields.addAll(Arrays.asList(clazz.getDeclaredFields()));

        List<FieldMeta> metas = new ArrayList<>();
        for (Field field : tempFields) {
            if (Collection.class.isAssignableFrom(field.getType())) {
                // 首版不支持子列表纵向合并
                continue;
            }
            if (field.isAnnotationPresent(Excel.class)) {
                if (!passIncludeExclude(field.getName(), null, includeFields, excludeFields)) {
                    continue;
                }
                Excel attr = field.getAnnotation(Excel.class);
                if (matchType(attr, type, requireExportFlag)) {
                    field.setAccessible(true);
                    metas.add(FieldMeta.from(field, attr));
                }
            } else if (field.isAnnotationPresent(Excels.class)) {
                Excel[] attrs = field.getAnnotation(Excels.class).value();
                for (Excel attr : attrs) {
                    String key = field.getName() + "." + attr.targetAttr();
                    if (!passIncludeExclude(field.getName(), key, includeFields, excludeFields)) {
                        continue;
                    }
                    if (matchType(attr, type, requireExportFlag)) {
                        field.setAccessible(true);
                        metas.add(FieldMeta.from(field, attr));
                    }
                }
            }
        }
        metas.sort(Comparator.comparingInt(m -> m.excel.sort()));
        return metas;
    }

    private static boolean matchType(Excel attr, Type type, boolean requireExportFlag) {
        if (attr == null) {
            return false;
        }
        if (attr.type() != Type.ALL && attr.type() != type) {
            return false;
        }
        return !requireExportFlag || attr.isExport();
    }

    /**
     * include 优先；Excels 场景用 field.targetAttr 全名匹配（与旧版 POI 实现一致）
     */
    private static boolean passIncludeExclude(String fieldName, String excelKey, String[] includeFields,
                                              String[] excludeFields) {
        if (StringUtils.isNotEmpty(includeFields)) {
            if (excelKey != null) {
                return ArrayUtils.contains(includeFields, excelKey);
            }
            return ArrayUtils.contains(includeFields, fieldName);
        }
        if (StringUtils.isNotEmpty(excludeFields)) {
            if (excelKey != null) {
                return !ArrayUtils.contains(excludeFields, excelKey);
            }
            return !ArrayUtils.contains(excludeFields, fieldName);
        }
        return true;
    }

    private static String resolveDictLabel(String dictType, String value, String separator,
                                           Map<String, String> dictCellCache) {
        if (StringUtils.isEmpty(dictType) || value == null) {
            return value;
        }
        if (dictCellCache == null) {
            return ExcelConvertUtils.convertDictByExp(value, dictType, separator);
        }
        String cacheKey = dictType + '\0' + separator + '\0' + value;
        return dictCellCache.computeIfAbsent(cacheKey, k -> ExcelConvertUtils.convertDictByExp(value, dictType, separator));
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

    private static Object convertToFieldType(Class<?> fieldType, Object val, FieldMeta meta) {
        if (val == null || "".equals(val)) {
            return null;
        }
        if (String.class == fieldType) {
            String s = Convert.toStr(val);
            if (s != null && s.matches("^\\d+\\.0$")) {
                return StringUtils.substringBefore(s, ".0");
            }
            if (StringUtils.isNotEmpty(meta.dateFormat)) {
                return parseDateToStr(meta.dateFormat, val);
            }
            return Convert.toStr(val);
        }
        if ((Integer.TYPE == fieldType || Integer.class == fieldType) && StringUtils.isNumeric(Convert.toStr(val))) {
            return Convert.toInt(val);
        }
        if ((Long.TYPE == fieldType || Long.class == fieldType) && StringUtils.isNumeric(Convert.toStr(val))) {
            return Convert.toLong(val);
        }
        if (Double.TYPE == fieldType || Double.class == fieldType) {
            return Convert.toDouble(val);
        }
        if (Float.TYPE == fieldType || Float.class == fieldType) {
            return Convert.toFloat(val);
        }
        if (BigDecimal.class == fieldType) {
            return Convert.toBigDecimal(val);
        }
        if (Date.class == fieldType) {
            if (val instanceof Date) {
                return val;
            }
            return DateUtils.parseDate(val);
        }
        if (Boolean.TYPE == fieldType || Boolean.class == fieldType) {
            return Convert.toBool(val, false);
        }
        return val;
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

    public enum ConvertType {
        DATE, EXP, DICT, DECIMAL, PLAIN
    }

    /**
     * 单个导出/导入列元数据
     */
    public static final class FieldMeta {
        public final Field field;

        public final Excel excel;

        public final ConvertType convertType;

        public final String[] targetAttrs;

        public final String dateFormat;

        public final Map<String, String> expMap;

        public final String dictType;

        public final String separator;

        public final int scale;

        /**
         * {@link Excel#roundingMode()} 返回 BigDecimal 常量 int
         */
        public final int roundingModeInt;

        public final String defaultValue;

        public final String suffix;

        private FieldMeta(Field field, Excel excel, ConvertType convertType, String[] targetAttrs, String dateFormat,
                          Map<String, String> expMap, String dictType, String separator, int scale, int roundingModeInt,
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

        static FieldMeta from(Field field, Excel attr) {
            String[] targetAttrs = null;
            if (StringUtils.isNotEmpty(attr.targetAttr())) {
                targetAttrs = attr.targetAttr().contains(".") ? attr.targetAttr().split("[.]")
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
            return new FieldMeta(field, attr, type, targetAttrs, dateFormat, expMap, dictType, attr.separator(),
                attr.scale(), attr.roundingMode(), defaultValue, suffix);
        }
    }
}
