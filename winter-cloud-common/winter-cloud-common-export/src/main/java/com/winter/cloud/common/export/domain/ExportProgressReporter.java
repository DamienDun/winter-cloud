package com.winter.cloud.common.export.domain;

/**
 * 异步导出进度回调（0~100），由业务在分批写 Excel 时上报。
 */
@FunctionalInterface
public interface ExportProgressReporter {

    ExportProgressReporter NOOP = progress -> {
    };

    /**
     * @param progressPercent 进度百分比，建议单调递增且勿直接报 100（留给最终成功态）
     */
    void report(int progressPercent);
}
