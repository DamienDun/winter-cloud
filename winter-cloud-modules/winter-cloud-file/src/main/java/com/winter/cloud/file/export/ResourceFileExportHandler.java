package com.winter.cloud.file.export;

import com.github.pagehelper.PageHelper;
import com.winter.cloud.common.core.utils.poi.ExcelDataProvider;
import com.winter.cloud.common.export.handler.ExportHandler;
import com.winter.cloud.file.domain.entity.ResourceFile;
import com.winter.cloud.file.domain.vo.ResourceFileExportVo;
import com.winter.cloud.file.service.IResourceFileService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * 资源文件异步导出处理器
 */
@Component
public class ResourceFileExportHandler implements ExportHandler<ResourceFile, ResourceFileExportVo> {

    public static final String BIZ_TYPE = "resourceFile";

    private final IResourceFileService resourceFileService;

    public ResourceFileExportHandler(IResourceFileService resourceFileService) {
        this.resourceFileService = resourceFileService;
    }

    @Override
    public String bizType() {
        return BIZ_TYPE;
    }

    @Override
    public Class<ResourceFile> queryClass() {
        return ResourceFile.class;
    }

    /** 资源列表暂无独立导出菜单权限，登录即可；若后续加菜单则在此返回 perms */
    @Override
    public String permission() {
        return null;
    }

    @Override
    public String logTitle() {
        return "资源文件";
    }

    @Override
    public Class<ResourceFileExportVo> excelClass() {
        return ResourceFileExportVo.class;
    }

    @Override
    public String sheetName(ResourceFile query) {
        return "资源文件";
    }

    @Override
    public String fileName(ResourceFile query) {
        return "资源文件";
    }

    @Override
    public Long estimateCount(ResourceFile query) {
        return resourceFileService.countResourceFile(query);
    }

    @Override
    public ExcelDataProvider<ResourceFileExportVo> dataProvider(ResourceFile query) {
        return (pageNum, pageSize) -> {
            // 流式导出按页取数，关闭 count 查询以降低开销
            PageHelper.startPage(pageNum, pageSize, false);
            try {
                List<ResourceFile> rows = resourceFileService.selectResourceFileList(query);
                List<ResourceFileExportVo> vos = new ArrayList<>(rows == null ? 0 : rows.size());
                if (rows != null) {
                    for (ResourceFile row : rows) {
                        vos.add(toVo(row));
                    }
                }
                return vos;
            } finally {
                PageHelper.clearPage();
            }
        };
    }

    private ResourceFileExportVo toVo(ResourceFile row) {
        ResourceFileExportVo vo = new ResourceFileExportVo();
        if (row == null) {
            return vo;
        }
        vo.setOriginName(row.getOriginName());
        vo.setFileType(row.getFileType());
        vo.setSizeText(formatSize(row.getLength()));
        vo.setChannelId(row.getChannelId());
        vo.setBucketName(row.getBucketName());
        vo.setPath(row.getPath());
        vo.setFileMd5(row.getFileMd5());
        vo.setGmtCreate(row.getGmtCreate());
        vo.setGmtModified(row.getGmtModified());
        return vo;
    }

    private String formatSize(Long bytes) {
        if (bytes == null) {
            return "-";
        }
        long n = bytes;
        if (n < 1024) {
            return n + " B";
        }
        if (n < 1024 * 1024) {
            return String.format("%.2f KB", n / 1024.0);
        }
        if (n < 1024L * 1024 * 1024) {
            return String.format("%.2f MB", n / (1024.0 * 1024));
        }
        return String.format("%.2f GB", n / (1024.0 * 1024 * 1024));
    }
}
