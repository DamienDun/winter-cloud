/**
 * 网关 Path 前缀对齐：Nacos 路由为 /winter-auth|system|file|gen|.../**
 * 前端业务 API 仍写短前缀（/auth、/system、/code…），在发请求前统一改写。
 * 验证码 /code 挂在网关本机，不改写。
 */

const PREFIX_MAP = {
  auth: 'winter-auth',
  system: 'winter-system',
  file: 'winter-file',
  // 代码生成：前端历史短前缀 /code，网关路由为 /winter-gen
  code: 'winter-gen',
  datasource: 'winter-datasource',
  xxljob: 'winter-xxljob',
  chat: 'winter-chat'
}

/**
 * 将短前缀路径改写为网关 winter-* 路径。
 * @param {string} url 相对路径，可带 query；也可已含 VUE_APP_BASE_API
 * @returns {string} 改写后的相对路径（不含 baseAPI）或原样
 */
export function rewriteGatewayPath(url) {
  if (!url || typeof url !== 'string') {
    return url
  }
  let path = url
  const base = process.env.VUE_APP_BASE_API
  if (base && path.startsWith(base)) {
    path = path.slice(base.length) || '/'
  }
  // 协议绝对地址不改
  if (/^https?:\/\//i.test(path)) {
    return url
  }

  const qIndex = path.indexOf('?')
  const pathname = qIndex >= 0 ? path.slice(0, qIndex) : path
  const query = qIndex >= 0 ? path.slice(qIndex) : ''

  // 网关本机验证码（精确匹配 /code，不要误伤 /code/gen）
  if (pathname === '/code' || pathname === 'code') {
    return (pathname.startsWith('/') ? pathname : '/' + pathname) + query
  }
  // 已是 winter-* 前缀
  if (/^\/?winter-/.test(pathname)) {
    return (pathname.startsWith('/') ? pathname : '/' + pathname) + query
  }

  const normalized = pathname.startsWith('/') ? pathname : '/' + pathname
  const match = normalized.match(/^\/([^/]+)(\/.*)?$/)
  if (!match) {
    return path
  }
  const mapped = PREFIX_MAP[match[1]]
  if (!mapped) {
    return (pathname.startsWith('/') ? pathname : '/' + pathname) + query
  }
  return '/' + mapped + (match[2] || '') + query
}

/**
 * 拼出带 baseAPI 的完整请求地址（el-upload action 等直连场景）。
 * @param {string} path 业务短路径，如 /file/upload
 */
export function toGatewayApiUrl(path) {
  const rewritten = rewriteGatewayPath(path)
  const base = process.env.VUE_APP_BASE_API || ''
  if (!rewritten) {
    return base
  }
  if (/^https?:\/\//i.test(rewritten)) {
    return rewritten
  }
  return base + (rewritten.startsWith('/') ? rewritten : '/' + rewritten)
}