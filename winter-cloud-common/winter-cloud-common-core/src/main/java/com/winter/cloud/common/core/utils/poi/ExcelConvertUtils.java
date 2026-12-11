package com.winter.cloud.common.core.utils.poi;

import com.winter.cloud.common.core.utils.SpringUtils;
import com.winter.cloud.common.core.utils.StringUtils;

/**
 * Excel 表达式 / 字典转换工具（供 EasyExcel 与旧 POI 实现共用）。
 */
public final class ExcelConvertUtils {

    /** 注解表达式默认分隔符，如 0=男,1=女 */
    public static final String SEPARATOR = ",";

    /** 流式导出默认每页拉取条数 */
    public static final int DEFAULT_STREAM_FETCH_SIZE = 1000;

    private ExcelConvertUtils() {
    }

    /**
     * 解析导出值，如 0=男,1=女,2=未知
     *
     * @param propertyValue 参数值
     * @param converterExp  翻译注解
     * @param separator     多值分隔符
     * @return 解析后值
     */
    public static String convertByExp(String propertyValue, String converterExp, String separator) {
        StringBuilder propertyString = new StringBuilder();
        String[] convertSource = converterExp.split(SEPARATOR);
        for (String item : convertSource) {
            String[] itemArray = item.split("=");
            if (StringUtils.containsAny(propertyValue, separator)) {
                for (String value : propertyValue.split(separator)) {
                    if (itemArray[0].equals(value)) {
                        propertyString.append(itemArray[1] + separator);
                        break;
                    }
                }
            } else {
                if (itemArray[0].equals(propertyValue)) {
                    return itemArray[1];
                }
            }
        }
        return StringUtils.stripEnd(propertyString.toString(), separator);
    }

    /**
     * 反向解析值，如 男=0,女=1,未知=2
     *
     * @param propertyValue 参数值
     * @param converterExp  翻译注解
     * @param separator     多值分隔符
     * @return 解析后值
     */
    public static String reverseByExp(String propertyValue, String converterExp, String separator) {
        StringBuilder propertyString = new StringBuilder();
        String[] convertSource = converterExp.split(SEPARATOR);
        for (String item : convertSource) {
            String[] itemArray = item.split("=");
            if (StringUtils.containsAny(propertyValue, separator)) {
                for (String value : propertyValue.split(separator)) {
                    if (itemArray[1].equals(value)) {
                        propertyString.append(itemArray[0] + separator);
                        break;
                    }
                }
            } else {
                if (itemArray[1].equals(propertyValue)) {
                    return itemArray[0];
                }
            }
        }
        return StringUtils.stripEnd(propertyString.toString(), separator);
    }

    /**
     * 解析字典值（导出：value → label）
     */
    public static String convertDictByExp(String dictValue, String dictType, String separator) {
        ExcelDictHandler handler = resolveExcelDictHandler();
        if (handler == null) {
            return dictValue;
        }
        return handler.getDictLabel(dictType, dictValue, separator);
    }

    /**
     * 反向解析字典值（导入：label → value）
     */
    public static String reverseDictByExp(String dictLabel, String dictType, String separator) {
        ExcelDictHandler handler = resolveExcelDictHandler();
        if (handler == null) {
            return dictLabel;
        }
        return handler.getDictValue(dictType, dictLabel, separator);
    }

    /**
     * 获取字典标签数组（导入模板下拉）
     */
    public static String[] getDictLabelArr(String dictType) {
        ExcelDictHandler handler = resolveExcelDictHandler();
        if (handler == null) {
            return new String[0];
        }
        String[] labels = handler.getDictLabelArr(dictType);
        return labels != null ? labels : new String[0];
    }

    /**
     * 解析 security 模块注册的字典处理器；未注册时返回 null（不影响无字典导出）
     */
    private static ExcelDictHandler resolveExcelDictHandler() {
        try {
            return SpringUtils.getBean(ExcelDictHandler.class);
        } catch (Exception e) {
            return null;
        }
    }
}
