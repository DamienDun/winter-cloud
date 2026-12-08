import { getToken } from '@/utils/auth'

/**
 * IM WebSocket 客户端：连接、心跳、重连、消息分发
 */
class ChatWebSocket {
  constructor() {
    this.ws = null
    this.handlers = []
    this.heartbeatTimer = null
    this.reconnectTimer = null
    this.manualClose = false
    this.reconnectDelay = 2000
  }

  connect() {
    this.manualClose = false
    const token = getToken()
    if (!token) {
      return
    }
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    // 开发经 /dev-api 代理到网关；生产同域反代网关
    const host = process.env.VUE_APP_WS_HOST || window.location.host
    const baseApi = process.env.VUE_APP_BASE_API || ''
    const url = protocol + '//' + host + baseApi + '/winter-chat/ws?token=' + encodeURIComponent(token)
    if (this.ws && (this.ws.readyState === WebSocket.OPEN || this.ws.readyState === WebSocket.CONNECTING)) {
      return
    }
    this.ws = new WebSocket(url)
    this.ws.onopen = () => {
      this.reconnectDelay = 2000
      this.startHeartbeat()
    }
    this.ws.onmessage = (evt) => {
      let data
      try {
        data = JSON.parse(evt.data)
      } catch (e) {
        return
      }
      this.handlers.forEach(fn => {
        try { fn(data) } catch (err) { /* ignore */ }
      })
    }
    this.ws.onclose = () => {
      this.stopHeartbeat()
      if (!this.manualClose) {
        this.scheduleReconnect()
      }
    }
    this.ws.onerror = () => {
      // onclose 会触发重连
    }
  }

  scheduleReconnect() {
    if (this.reconnectTimer) {
      return
    }
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null
      this.connect()
      this.reconnectDelay = Math.min(this.reconnectDelay * 1.5, 15000)
    }, this.reconnectDelay)
  }

  startHeartbeat() {
    this.stopHeartbeat()
    this.heartbeatTimer = setInterval(() => {
      this.send({ type: 'PING' })
    }, 25000)
  }

  stopHeartbeat() {
    if (this.heartbeatTimer) {
      clearInterval(this.heartbeatTimer)
      this.heartbeatTimer = null
    }
  }

  onMessage(fn) {
    this.handlers.push(fn)
    return () => {
      this.handlers = this.handlers.filter(h => h !== fn)
    }
  }

  send(obj) {
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      this.ws.send(JSON.stringify(obj))
      return true
    }
    return false
  }

  close() {
    this.manualClose = true
    this.stopHeartbeat()
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
    if (this.ws) {
      this.ws.close()
      this.ws = null
    }
  }
}

export default new ChatWebSocket()
