package com.winter.cloud.system.export;

import com.github.pagehelper.PageHelper;
import com.winter.cloud.common.core.utils.poi.ExcelDataProvider;
import com.winter.cloud.common.export.handler.ExportHandler;
import com.winter.cloud.system.api.domain.SysOperLog;
import com.winter.cloud.system.service.ISysOperLogService;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * 操作日志异步导出处理器
 */
@Component
public class SysOperLogExportHandler implements ExportHandler<SysOperLog, SysOperLog> {

    public static final String BIZ_TYPE = "sysOperLog";

    private final ISysOperLogService operLogService;

    public SysOperLogExportHandler(ISysOperLogService operLogService) {
        this.operLogService = operLogService;
    }

    @Override
    public String bizType() {
        return BIZ_TYPE;
    }

    @Override
    public Class<SysOperLog> queryClass() {
        return SysOperLog.class;
    }

    @Override
    public String permission() {
        return "system:operlog:export";
    }

    @Override
    public String logTitle() {
        return "操作日志";
    }

    @Override
    public Class<SysOperLog> excelClass() {
        return SysOperLog.class;
    }

    @Override
    public String sheetName(SysOperLog query) {
        return "操作日志";
    }

    @Override
    public String fileName(SysOperLog query) {
        return "操作日志";
    }

    @Override
    public ExcelDataProvider<SysOperLog> dataProvider(SysOperLog query) {
        return (pageNum, pageSize) -> {
            PageHelper.startPage(pageNum, pageSize, false);
            try {
                List<SysOperLog> rows = operLogService.selectOperLogList(query == null ? new SysOperLog() : query);
                return rows == null ? Collections.emptyList() : rows;
            } finally {
                PageHelper.clearPage();
            }
        };
    }
}
