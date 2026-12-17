package com.winter.cloud.common.export.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 导出组件配置：winter.export.*
 */
@ConfigurationProperties(prefix = "winter.export")
public class ExportProperties {

    /**
     * 是否启用自动配置
     */
    private boolean enabled = true;

    /**
     * 预估行数 &lt;= 该值时走同步导出；未知行数时看 asyncWhenUnknown
     */
    private long syncMaxRows = 10000L;

    /**
     * estimateCount 为 null 时是否强制异步
     */
    private boolean asyncWhenUnknown = true;

    /**
     * 每页拉取条数
     */
    private int fetchSize = 1000;

    /**
     * 同一用户最大进行中任务数
     */
    private int maxRunningPerUser = 2;

    /**
     * 任务 Redis TTL（秒），默认 24 小时
     */
    private long taskTtlSeconds = 24L * 3600;

    /**
     * 本地 staging 目录（仅生成过程使用，上传后即删）。
     * 未配置时由 {@link com.winter.cloud.common.export.service.ExportFileService} 按 WinterConfig.profile 解析。
     */
    private String fileDir;

    /**
     * 是否将异步导出结果上传到文件服务（对象存储）。
     * 默认 true：多节点部署时任意实例可下载；false 时仅本地落盘（单机兜底）。
     */
    private boolean useObjectStorage = true;

    /**
     * 上传到 file 服务时的 module 标识
     */
    private String storageModule = "export";

    /**
     * 上传到 file 服务时的对象目录前缀
     */
    private String storageFolder = "export/async";

    /**
     * 下载成功后是否立即删除对象存储中的文件。
     * 默认 true：每次导出都是新任务/新条件，下载后无需保留。
     */
    private boolean deleteAfterDownload = true;

    /**
     * 是否开启本地 staging 过期清理（默认开启）
     */
    private boolean cleanupEnabled = true;

    /**
     * 清理扫描间隔（毫秒），默认 1 小时
     */
    private long cleanupIntervalMs = 3600_000L;

    /**
     * 本地文件保留时长（秒）。
     * &lt;=0 时跟随 {@link #taskTtlSeconds}，与 Redis 任务过期对齐。
     */
    private long fileRetainSeconds = 0L;

    /**
     * 导出线程池核心数
     */
    private int poolCoreSize = 2;

    /**
     * 导出线程池最大数
     */
    private int poolMaxSize = 4;

    /**
     * 导出线程池队列容量
     */
    private int poolQueueCapacity = 100;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public long getSyncMaxRows() {
        return syncMaxRows;
    }

    public void setSyncMaxRows(long syncMaxRows) {
        this.syncMaxRows = syncMaxRows;
    }

    public boolean isAsyncWhenUnknown() {
        return asyncWhenUnknown;
    }

    public void setAsyncWhenUnknown(boolean asyncWhenUnknown) {
        this.asyncWhenUnknown = asyncWhenUnknown;
    }

    public int getFetchSize() {
        return fetchSize;
    }

    public void setFetchSize(int fetchSize) {
        this.fetchSize = fetchSize;
    }

    public int getMaxRunningPerUser() {
        return maxRunningPerUser;
    }

    public void setMaxRunningPerUser(int maxRunningPerUser) {
        this.maxRunningPerUser = maxRunningPerUser;
    }

    public long getTaskTtlSeconds() {
        return taskTtlSeconds;
    }

    public void setTaskTtlSeconds(long taskTtlSeconds) {
        this.taskTtlSeconds = taskTtlSeconds;
    }

    public String getFileDir() {
        return fileDir;
    }

    public void setFileDir(String fileDir) {
        this.fileDir = fileDir;
    }

    public boolean isUseObjectStorage() {
        return useObjectStorage;
    }

    public void setUseObjectStorage(boolean useObjectStorage) {
        this.useObjectStorage = useObjectStorage;
    }

    public String getStorageModule() {
        return storageModule;
    }

    public void setStorageModule(String storageModule) {
        this.storageModule = storageModule;
    }

    public String getStorageFolder() {
        return storageFolder;
    }

    public void setStorageFolder(String storageFolder) {
        this.storageFolder = storageFolder;
    }

    public boolean isDeleteAfterDownload() {
        return deleteAfterDownload;
    }

    public void setDeleteAfterDownload(boolean deleteAfterDownload) {
        this.deleteAfterDownload = deleteAfterDownload;
    }

    public boolean isCleanupEnabled() {
        return cleanupEnabled;
    }

    public void setCleanupEnabled(boolean cleanupEnabled) {
        this.cleanupEnabled = cleanupEnabled;
    }

    public long getCleanupIntervalMs() {
        return cleanupIntervalMs;
    }

    public void setCleanupIntervalMs(long cleanupIntervalMs) {
        this.cleanupIntervalMs = cleanupIntervalMs;
    }

    public long getFileRetainSeconds() {
        return fileRetainSeconds;
    }

    public void setFileRetainSeconds(long fileRetainSeconds) {
        this.fileRetainSeconds = fileRetainSeconds;
    }

    /**
     * 实际文件保留秒数：未单独配置时与任务 TTL 一致
     */
    public long resolveFileRetainSeconds() {
        return fileRetainSeconds > 0 ? fileRetainSeconds : Math.max(60L, taskTtlSeconds);
    }

    public int getPoolCoreSize() {
        return poolCoreSize;
    }

    public void setPoolCoreSize(int poolCoreSize) {
        this.poolCoreSize = poolCoreSize;
    }

    public int getPoolMaxSize() {
        return poolMaxSize;
    }

    public void setPoolMaxSize(int poolMaxSize) {
        this.poolMaxSize = poolMaxSize;
    }

    public int getPoolQueueCapacity() {
        return poolQueueCapacity;
    }

    public void setPoolQueueCapacity(int poolQueueCapacity) {
        this.poolQueueCapacity = poolQueueCapacity;
    }
}
