import request from '@/utils/request'
import { submitExport, getExportTask, downloadExport } from '@/api/common/asyncExport'

const SERVICE = '/file'
const BIZ_TYPE = 'resourceFile'

export function listResourceFile(query) {
  return request({
    url: '/file/list',
    method: 'get',
    params: query
  })
}

export function getResourceFile(id) {
  return request({
    url: '/file/' + id,
    method: 'get'
  })
}

export function delResourceFile(ids) {
  return request({
    url: '/file/' + ids,
    method: 'delete'
  })
}

/** 提交资源文件异步导出任务 */
export function exportResourceFile(query) {
  return submitExport(SERVICE, BIZ_TYPE, query)
}

/** 查询导出任务进度 */
export function getResourceFileExportTask(taskId) {
  return getExportTask(SERVICE, taskId)
}

/** 下载已完成的导出文件 */
export function downloadResourceFileExport(taskId, fileName) {
  return downloadExport(SERVICE, taskId, fileName || '资源文件.xlsx')
}
