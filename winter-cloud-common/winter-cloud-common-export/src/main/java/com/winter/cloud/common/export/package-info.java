/**
 * Excel 同步/异步导出公共组件。
 * <p>
 * 接入步骤：
 * <ol>
 *   <li>业务服务依赖 {@code winter-cloud-common-export}（需已有 Redis）</li>
 *   <li>实现 {@link com.winter.cloud.common.export.handler.ExportHandler} 并注册为 Spring Bean</li>
 *   <li>注入 {@link com.winter.cloud.common.export.service.ExportFacade}：
 *     <ul>
 *       <li>{@code decideMode} → 小数据 {@code exportSync} 直接下载</li>
 *       <li>大数据 {@code submitAsync} 返回 taskId，前端轮询 {@code getTask}，完成后 {@code download}</li>
 *     </ul>
 *   </li>
 * </ol>
 * 配置项前缀：{@code winter.export}（见 {@link com.winter.cloud.common.export.config.ExportProperties}）。
 * 异步结果默认上传文件服务（{@code use-object-storage=true}），任务仅存访问 URL，多节点可下载；
 * 本地目录仅作 staging。下载后默认删除对象（{@code delete-after-download=true}）；
 * staging 残留由 {@code cleanup-enabled} 定时清理。
 * </p>
 */
package com.winter.cloud.common.export;
