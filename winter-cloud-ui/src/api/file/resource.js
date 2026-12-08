import request from '@/utils/request'
import axios from 'axios'
import { saveAs } from 'file-saver'
import { getToken } from '@/utils/auth'
import { blobValidate } from '@/utils/ruoyi'
import { Message } from 'element-ui'
import errorCode from '@/utils/errorCode'

const baseURL = process.env.VUE_APP_BASE_API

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
  return request({
    url: '/file/export',
    method: 'post',
    data: query
  })
}

/** 查询导出任务进度 */
export function getResourceFileExportTask(taskId) {
  return request({
    url: '/file/export/task/' + taskId,
    method: 'get'
  })
}

/** 下载已完成的导出文件 */
export function downloadResourceFileExport(taskId, fileName) {
  return axios({
    method: 'get',
    url: baseURL + '/file/export/download/' + taskId,
    responseType: 'blob',
    headers: { Authorization: 'Bearer ' + getToken() }
  }).then(async (res) => {
    const isBlob = blobValidate(res.data)
    if (isBlob) {
      saveAs(new Blob([res.data]), fileName || '资源文件.xlsx')
      return
    }
    const resText = await res.data.text()
    const rspObj = JSON.parse(resText)
    const errMsg = errorCode[rspObj.code] || rspObj.msg || errorCode['default']
    Message.error(errMsg)
    return Promise.reject(new Error(errMsg))
  })
}
