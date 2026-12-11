/**
 * Excel 同步/异步导出公共组件。
 * <p>
 * 接入步骤：
 * <ol>
 *   <li>业务服务依赖 {@code winter-cloud-common-export}（需已有 Redis）</li>
 *   <li>实现 {@link com.winter.cloud.common.export.handler.ExportHandler} 并注册为 Spring Bean
 *       （声明 {@code bizType}/{@code queryClass}/{@code permission} 等）</li>
 *   <li>前端调用本服务上的公共接口（自动注册 {@link com.winter.cloud.common.export.web.CommonExportAsyncController}）：
 *     <ul>
 *       <li>{@code POST /export/{bizType}} 提交异步导出，body 为查询条件</li>
 *       <li>{@code GET /export/task/{taskId}} 查询进度</li>
 *       <li>{@code GET /export/download/{taskId}} 下载结果</li>
 *     </ul>
 *   </li>
 *   <li>也可注入 {@link com.winter.cloud.common.export.service.ExportFacade} 自行封装同步/异步逻辑</li>
 * </ol>
 * 配置项前缀：{@code winter.export}（见 {@link com.winter.cloud.common.export.config.ExportProperties}）。
 * 异步结果默认上传文件服务（{@code use-object-storage=true}），任务仅存访问 URL，多节点可下载；
 * 本地目录仅作 staging。下载后默认删除对象（{@code delete-after-download=true}）；
 * staging 残留由 {@code cleanup-enabled} 定时清理。
 * </p>
 */
package com.winter.cloud.common.export;
