import axios from 'axios'
import { saveAs } from 'file-saver'
import { getToken } from '@/utils/auth'
import { blobValidate } from '@/utils/ruoyi'
import { Message } from 'element-ui'
import errorCode from '@/utils/errorCode'
import { toGatewayApiUrl } from '@/utils/gatewayPath'

/**
 * 下载异步导出完成后的 Excel（blob）
 * @param {string} urlPath 相对网关路径，如 /system/operlog/export/download/{taskId}
 * @param {string} fileName 保存文件名
 */
export function downloadAsyncExportFile(urlPath, fileName) {
  return axios({
    method: 'get',
    url: toGatewayApiUrl(urlPath),
    responseType: 'blob',
    headers: { Authorization: 'Bearer ' + getToken() }
  }).then(async (res) => {
    const isBlob = blobValidate(res.data)
    if (isBlob) {
      saveAs(new Blob([res.data]), fileName || 'export.xlsx')
      return
    }
    const resText = await res.data.text()
    const rspObj = JSON.parse(resText)
    const errMsg = errorCode[rspObj.code] || rspObj.msg || errorCode['default']
    Message.error(errMsg)
    return Promise.reject(new Error(errMsg))
  })
}
