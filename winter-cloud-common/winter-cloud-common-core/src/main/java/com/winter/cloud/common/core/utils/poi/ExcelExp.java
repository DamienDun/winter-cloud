package com.winter.cloud.common.core.utils.poi;

import com.winter.cloud.common.core.utils.StringUtils;

import java.util.List;

/**
 * 多 Sheet 导出描述
 *
 * @param <T> 行类型
 */
public class ExcelExp<T> {
    /**
     * sheet 名称
     */
    private String sheetName;

    /**
     * sheet 标题
     */
    private String title;

    /**
     * 数据集
     */
    private List<T> data;

    /**
     * 行类型
     */
    private Class<T> clazz;

    public ExcelExp() {
    }

    public ExcelExp(String sheetName, List<T> data, Class<T> clazz) {
        this.sheetName = sheetName;
        this.title = StringUtils.EMPTY;
        this.data = data;
        this.clazz = clazz;
    }

    public ExcelExp(String sheetName, String title, List<T> data, Class<T> clazz) {
        this.sheetName = sheetName;
        this.title = title;
        this.data = data;
        this.clazz = clazz;
    }

    public String getSheetName() {
        return sheetName;
    }

    public void setSheetName(String sheetName) {
        this.sheetName = sheetName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public List<T> getData() {
        return data;
    }

    public void setData(List<T> data) {
        this.data = data;
    }

    public Class<T> getClazz() {
        return clazz;
    }

    public void setClazz(Class<T> clazz) {
        this.clazz = clazz;
    }
}
