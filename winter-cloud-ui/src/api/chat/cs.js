import request from '@/utils/request'

// 聊天写接口较频繁，放宽防重复提交窗口（全局默认 1000ms 过严）
const chatWriteHeaders = { interval: 200 }

export function upsertAgent(params) {
  return request({
    url: '/winter-chat/cs/agent',
    method: 'post',
    params: params,
    headers: chatWriteHeaders
  })
}

export function updateAgentStatus(status) {
  return request({
    url: '/winter-chat/cs/agent/status',
    method: 'put',
    params: { status },
    headers: chatWriteHeaders
  })
}

export function startCs(skillGroup) {
  return request({
    url: '/winter-chat/cs/start',
    method: 'post',
    params: { skillGroup },
    headers: chatWriteHeaders
  })
}

export function listQueue(skillGroup) {
  return request({
    url: '/winter-chat/cs/queue',
    method: 'get',
    params: { skillGroup }
  })
}

export function listServing() {
  return request({
    url: '/winter-chat/cs/serving',
    method: 'get'
  })
}

export function listCsHistory() {
  return request({
    url: '/winter-chat/cs/history',
    method: 'get'
  })
}

export function acceptTicket(ticketId) {
  return request({
    url: '/winter-chat/cs/accept/' + ticketId,
    method: 'post',
    headers: chatWriteHeaders
  })
}

export function transferTicket(ticketId, targetAgentUserId) {
  return request({
    url: '/winter-chat/cs/transfer/' + ticketId,
    method: 'post',
    params: { targetAgentUserId },
    headers: chatWriteHeaders
  })
}

export function closeTicket(ticketId, score) {
  return request({
    url: '/winter-chat/cs/close/' + ticketId,
    method: 'post',
    params: { score },
    headers: chatWriteHeaders
  })
}

export function monitorStats() {
  return request({
    url: '/winter-chat/monitor/stats',
    method: 'get'
  })
}
