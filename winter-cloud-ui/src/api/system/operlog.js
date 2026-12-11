import request from '@/utils/request'
import { submitExport, getExportTask, downloadExport } from '@/api/common/asyncExport'

const SERVICE = '/system'
const BIZ_TYPE = 'sysOperLog'

// 查询操作日志列表
export function list(query) {
  return request({
    url: '/system/operlog/list',
    method: 'get',
    params: query
  })
}

// 删除操作日志
export function delOperlog(operId) {
  return request({
    url: '/system/operlog/' + operId,
    method: 'delete'
  })
}

// 清空操作日志
export function cleanOperlog() {
  return request({
    url: '/system/operlog/clean',
    method: 'delete'
  })
}

/** 提交操作日志异步导出 */
export function exportOperlog(query) {
  return submitExport(SERVICE, BIZ_TYPE, query)
}

/** 查询操作日志导出任务进度 */
export function getOperlogExportTask(taskId) {
  return getExportTask(SERVICE, taskId)
}

/** 下载操作日志导出文件 */
export function downloadOperlogExport(taskId, fileName) {
  return downloadExport(SERVICE, taskId, fileName || '操作日志.xlsx')
}
