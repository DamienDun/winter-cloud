package com.winter.cloud.common.core.utils.poi;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import com.winter.cloud.common.core.constant.Constants;
import com.winter.cloud.common.core.constant.HttpStatus;
import com.winter.cloud.common.core.exception.UtilException;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.core.utils.poi.ExcelFieldResolver.FieldMeta;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.web.multipart.MultipartFile;

import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 基于 EasyExcel 的导入导出工具，兼用 {@link com.winter.cloud.common.core.annotation.Excel} 注解。
 * <p>
 * API 对齐旧版 {@link OldExcelUtil} 高频方法。
 * </p>
 *
 * @param <T> 行实体类型
 */
public class EasyExcelUtil<T> {
    private static final Logger log = LoggerFactory.getLogger(EasyExcelUtil.class);

    public static final int DEFAULT_STREAM_FETCH_SIZE = ExcelConvertUtils.DEFAULT_STREAM_FETCH_SIZE;

    private Class<T> clazz;

    private String[] includeFields;

    private String[] excludeFields;

    public EasyExcelUtil(Class<T> clazz) {
        this.clazz = clazz;
    }

    /**
     * 仅导出/导入指定列（字段名；Excels 用 field.targetAttr）
     *
     * @param fields 列属性名
     */
    public void showColumn(String... fields) {
        this.includeFields = fields;
    }

    /**
     * 隐藏 Excel 中列属性
     *
     * @param fields 列属性名
     */
    public void hideColumn(String... fields) {
        this.excludeFields = fields;
    }

    /**
     * 导出 list 到 Excel
     *
     * @param response  响应
     * @param list      导出数据集合
     * @param sheetName 工作表名称
     */
    public void exportExcel(HttpServletResponse response, List<T> list, String sheetName) {
        exportExcel(response, list, sheetName, StringUtils.EMPTY);
    }

    /**
     * 导出 list 到 Excel
     *
     * @param response  响应
     * @param list      导出数据集合
     * @param sheetName 工作表名称
     * @param title     标题
     */
    public void exportExcel(HttpServletResponse response, List<T> list, String sheetName, String title) {
        prepareResponse(response);
        try {
            writeExcel(response.getOutputStream(), list == null ? Collections.emptyList() : list, sheetName, title);
        } catch (Exception e) {
            log.error("导出Excel异常", e);
            throw new UtilException("导出Excel失败，请联系网站管理员！");
        }
    }

    /**
     * 导出导入模板
     *
     * @param response  响应
     * @param sheetName 工作表名称
     */
    public void importTemplateExcel(HttpServletResponse response, String sheetName) {
        importTemplateExcel(response, sheetName, StringUtils.EMPTY);
    }

    /**
     * 导出导入模板
     *
     * @param response  响应
     * @param sheetName 工作表名称
     * @param title     标题
     */
    public void importTemplateExcel(HttpServletResponse response, String sheetName, String title) {
        prepareResponse(response);
        try {
            List<FieldMeta> metas = ExcelFieldResolver.resolveImportFields(clazz, includeFields, excludeFields);
            List<List<String>> head = ExcelFieldResolver.buildHead(metas, title);
            EasyExcel.write(response.getOutputStream())
                    .head(head)
                    .registerWriteHandler(EasyExcelWriteStyles.poiCompatibleStyleStrategy())
                    .registerWriteHandler(EasyExcelWriteStyles.sheetSetupHandler(metas, title))
                    .sheet(sheetName)
                    .doWrite(Collections.emptyList());
        } catch (Exception e) {
            log.error("导出导入模板异常", e);
            throw new UtilException("导出Excel失败，请联系网站管理员！");
        }
    }

    /**
     * 导入 Excel（与用户导入一致：经 {@link ExcelImportSupport}，可按配置先解密）
     *
     * @param file          上传文件
     * @param importSupport 导入统一入口（winter.excel.import-decrypt-enabled）
     * @return 转换后的集合
     */
    public List<T> importExcel(MultipartFile file, ExcelImportSupport importSupport) throws IOException {
        if (importSupport == null) {
            throw new UtilException("ExcelImportSupport 不能为空");
        }
        return importExcel(importSupport.open(file));
    }

    /**
     * 导入 Excel（表头默认第 0 行）
     *
     * @param is 输入流
     * @return 转换后的集合
     */
    public List<T> importExcel(InputStream is) {
        return importExcel(is, 0);
    }

    /**
     * 导入 Excel
     *
     * @param is       输入流
     * @param titleNum 表头所在行号（从 0 开始），与 {@link OldExcelUtil#importExcel(InputStream, int)} 一致
     * @return 转换后的集合
     */
    public List<T> importExcel(InputStream is, int titleNum) {
        if (is == null) {
            throw new UtilException("导入文件流不能为空");
        }
        List<FieldMeta> metas = ExcelFieldResolver.resolveImportFields(clazz, includeFields, excludeFields);
        Map<String, FieldMeta> nameMetaMap = new HashMap<>(metas.size());
        for (FieldMeta meta : metas) {
            nameMetaMap.put(meta.excel.name(), meta);
        }
        ImportListener listener = new ImportListener(clazz, nameMetaMap);
        // headRowNumber = 表头占用行数；titleNum 为表头行下标
        EasyExcel.read(is, listener).sheet().headRowNumber(titleNum + 1).doRead();
        return listener.getRows();
    }

    /**
     * 流式导出（分页取数）
     *
     * @param response     响应
     * @param dataProvider 分页数据提供者
     * @param sheetName    工作表名称
     */
    public void exportExcelStream(HttpServletResponse response, ExcelDataProvider<T> dataProvider, String sheetName) {
        exportExcelStream(response, dataProvider, sheetName, StringUtils.EMPTY, DEFAULT_STREAM_FETCH_SIZE);
    }

    /**
     * 流式导出（分页取数）
     *
     * @param response     响应
     * @param dataProvider 分页数据提供者
     * @param sheetName    工作表名称
     * @param title        标题
     */
    public void exportExcelStream(HttpServletResponse response, ExcelDataProvider<T> dataProvider, String sheetName,
                                  String title) {
        exportExcelStream(response, dataProvider, sheetName, title, DEFAULT_STREAM_FETCH_SIZE);
    }

    /**
     * 流式导出（分页取数）
     *
     * @param response     响应
     * @param dataProvider 分页数据提供者
     * @param sheetName    工作表名称
     * @param title        标题
     * @param fetchSize    每页条数
     */
    public void exportExcelStream(HttpServletResponse response, ExcelDataProvider<T> dataProvider, String sheetName,
                                  String title, int fetchSize) {
        prepareResponse(response);
        response.addHeader(Constants.RESP_ACCESS_CONTROL_EXPOSE_HEADERS, Constants.RESP_HEADER_CODE);
        response.addHeader(Constants.RESP_HEADER_CODE, String.valueOf(HttpStatus.SUCCESS));
        try {
            exportExcelStream(response.getOutputStream(), dataProvider, sheetName, title, fetchSize);
        } catch (UtilException e) {
            throw e;
        } catch (Exception e) {
            log.error("流式导出Excel异常", e);
            throw new UtilException("导出Excel失败，请联系网站管理员！");
        }
    }

    /**
     * 流式导出到输出流（分页取数 + EasyExcel）
     *
     * @param outputStream 输出流
     * @param dataProvider 分页数据提供者
     * @param sheetName    工作表名称
     * @param title        标题
     * @param fetchSize    每页条数
     */
    public void exportExcelStream(OutputStream outputStream, ExcelDataProvider<T> dataProvider, String sheetName,
                                  String title, int fetchSize) {
        if (outputStream == null) {
            throw new UtilException("导出输出流不能为空");
        }
        if (dataProvider == null) {
            throw new UtilException("流式导出数据提供者不能为空");
        }
        if (fetchSize <= 0) {
            throw new UtilException("流式导出每页条数必须大于0");
        }
        try (EasyExcelStreamingExporter exporter = EasyExcelStreamingExporter.begin(outputStream)) {
            EasyExcelStreamingExporter.SheetContext sheet = exporter.openSheet(sheetName, clazz, title, includeFields,
                excludeFields);
            int pageNum = 1;
            while (true) {
                List<T> pageList = dataProvider.fetch(pageNum, fetchSize);
                if (pageList == null || pageList.isEmpty()) {
                    break;
                }
                exporter.appendRows(sheet, pageList);
                pageNum++;
            }
        } catch (UtilException e) {
            throw e;
        } catch (Exception e) {
            log.error("流式导出Excel异常", e);
            throw new UtilException("导出Excel失败，请联系网站管理员！");
        }
    }

    private void writeExcel(OutputStream out, List<T> list, String sheetName, String title) throws IOException {
        List<FieldMeta> metas = ExcelFieldResolver.resolveExportFields(clazz, includeFields, excludeFields);
        List<List<String>> head = ExcelFieldResolver.buildHead(metas, title);
        Map<String, String> dictCache = new HashMap<>();
        List<List<Object>> rows = new ArrayList<>(list.size());
        for (T vo : list) {
            rows.add(ExcelFieldResolver.toExportRow(metas, vo, dictCache));
        }
        EasyExcel.write(out)
                .head(head)
                .registerWriteHandler(EasyExcelWriteStyles.poiCompatibleStyleStrategy())
                .registerWriteHandler(EasyExcelWriteStyles.sheetSetupHandler(metas, title))
                .sheet(StringUtils.isNotEmpty(sheetName) ? sheetName : "Sheet1")
                .doWrite(rows);
    }

    private static void prepareResponse(HttpServletResponse response) {
        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setCharacterEncoding("utf-8");
    }

    /**
     * 按表头名映射列并组装实体
     */
    private static final class ImportListener<E> extends AnalysisEventListener<Map<Integer, String>> {
        private final Class<E> clazz;

        private final Map<String, FieldMeta> nameMetaMap;

        private final List<E> rows = new ArrayList<>();

        private Map<Integer, FieldMeta> columnMetaMap = Collections.emptyMap();

        private ImportListener(Class<E> clazz, Map<String, FieldMeta> nameMetaMap) {
            this.clazz = clazz;
            this.nameMetaMap = nameMetaMap;
        }

        @Override
        public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext context) {
            Map<Integer, FieldMeta> map = new HashMap<>();
            if (headMap != null) {
                for (Map.Entry<Integer, String> entry : headMap.entrySet()) {
                    FieldMeta meta = nameMetaMap.get(entry.getValue());
                    if (meta != null) {
                        map.put(entry.getKey(), meta);
                    }
                }
            }
            this.columnMetaMap = map;
        }

        @Override
        public void invoke(Map<Integer, String> data, AnalysisContext context) {
            if (data == null || data.isEmpty() || columnMetaMap.isEmpty()) {
                return;
            }
            boolean emptyRow = true;
            for (String value : data.values()) {
                if (StringUtils.isNotEmpty(value)) {
                    emptyRow = false;
                    break;
                }
            }
            if (emptyRow) {
                return;
            }
            try {
                E entity = clazz.getDeclaredConstructor().newInstance();
                for (Map.Entry<Integer, FieldMeta> entry : columnMetaMap.entrySet()) {
                    ExcelFieldResolver.applyImportValue(entity, entry.getValue(), data.get(entry.getKey()));
                }
                rows.add(entity);
            } catch (Exception ex) {
                throw new UtilException("解析Excel行失败：" + ex.getMessage());
            }
        }

        @Override
        public void doAfterAllAnalysed(AnalysisContext context) {
        }

        private List<E> getRows() {
            return rows;
        }
    }
}
