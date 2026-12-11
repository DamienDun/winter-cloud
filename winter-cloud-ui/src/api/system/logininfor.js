import request from '@/utils/request'
import { submitExport, getExportTask, downloadExport } from '@/api/common/asyncExport'

const SERVICE = '/system'
const BIZ_TYPE = 'sysLogininfor'

// 查询登录日志列表
export function list(query) {
  return request({
    url: '/system/logininfor/list',
    method: 'get',
    params: query
  })
}

// 删除登录日志
export function delLogininfor(infoId) {
  return request({
    url: '/system/logininfor/' + infoId,
    method: 'delete'
  })
}

// 解锁用户登录状态
export function unlockLogininfor(userName) {
  return request({
    url: '/system/logininfor/unlock/' + userName,
    method: 'get'
  })
}

// 清空登录日志
export function cleanLogininfor() {
  return request({
    url: '/system/logininfor/clean',
    method: 'delete'
  })
}

/** 提交登录日志异步导出 */
export function exportLogininfor(query) {
  return submitExport(SERVICE, BIZ_TYPE, query)
}

/** 查询登录日志导出任务进度 */
export function getLogininforExportTask(taskId) {
  return getExportTask(SERVICE, taskId)
}

/** 下载登录日志导出文件 */
export function downloadLogininforExport(taskId, fileName) {
  return downloadExport(SERVICE, taskId, fileName || '登录日志.xlsx')
}
