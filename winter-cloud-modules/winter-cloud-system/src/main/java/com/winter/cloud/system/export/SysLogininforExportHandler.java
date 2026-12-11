package com.winter.cloud.system.export;

import com.github.pagehelper.PageHelper;
import com.winter.cloud.common.core.utils.poi.ExcelDataProvider;
import com.winter.cloud.common.export.handler.ExportHandler;
import com.winter.cloud.system.api.domain.SysLogininfor;
import com.winter.cloud.system.service.ISysLogininforService;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;

/**
 * 登录日志异步导出处理器
 */
@Component
public class SysLogininforExportHandler implements ExportHandler<SysLogininfor, SysLogininfor> {

    public static final String BIZ_TYPE = "sysLogininfor";

    private final ISysLogininforService logininforService;

    public SysLogininforExportHandler(ISysLogininforService logininforService) {
        this.logininforService = logininforService;
    }

    @Override
    public String bizType() {
        return BIZ_TYPE;
    }

    @Override
    public Class<SysLogininfor> queryClass() {
        return SysLogininfor.class;
    }

    @Override
    public String permission() {
        return "system:logininfor:export";
    }

    @Override
    public String logTitle() {
        return "登录日志";
    }

    @Override
    public Class<SysLogininfor> excelClass() {
        return SysLogininfor.class;
    }

    @Override
    public String sheetName(SysLogininfor query) {
        return "登录日志";
    }

    @Override
    public String fileName(SysLogininfor query) {
        return "登录日志";
    }

    @Override
    public ExcelDataProvider<SysLogininfor> dataProvider(SysLogininfor query) {
        return (pageNum, pageSize) -> {
            PageHelper.startPage(pageNum, pageSize, false);
            try {
                List<SysLogininfor> rows = logininforService.selectLogininforList(
                        query == null ? new SysLogininfor() : query);
                return rows == null ? Collections.emptyList() : rows;
            } finally {
                PageHelper.clearPage();
            }
        };
    }
}
