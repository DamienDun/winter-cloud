import request from '@/utils/request'
import { downloadAsyncExportFile } from '@/utils/asyncExportDownload'

/**
 * 公共异步导出 API（对应后端 CommonExportAsyncController）
 * @param {string} servicePrefix 网关服务前缀，如 /file、/system
 * @param {string} bizType ExportHandler.bizType()
 */

export function submitExport(servicePrefix, bizType, query) {
  return request({
    url: servicePrefix + '/export/' + bizType,
    method: 'post',
    data: query || {}
  })
}

export function getExportTask(servicePrefix, taskId) {
  return request({
    url: servicePrefix + '/export/task/' + taskId,
    method: 'get'
  })
}

export function downloadExport(servicePrefix, taskId, fileName) {
  return downloadAsyncExportFile(servicePrefix + '/export/download/' + taskId, fileName)
}
