/**
 * WeChat emoji: store as [微笑].
 * Panel and common faces use 128px PNG; leftover classic faces fall back to 24px GIF.
 */
const NAMES = ['\u5fae\u7b11','\u6487\u5634','\u8272','\u53d1\u5446','\u5f97\u610f','\u6d41\u6cea','\u5bb3\u7f9e','\u95ed\u5634','\u7761','\u5927\u54ed','\u5c34\u5c2c','\u53d1\u6012','\u8c03\u76ae','\u5472\u7259','\u60ca\u8bb6','\u96be\u8fc7','\u9177','\u51b7\u6c57','\u6293\u72c2','\u5410','\u5077\u7b11','\u6109\u5feb','\u767d\u773c','\u50b2\u6162','\u9965\u997f','\u56f0','\u60ca\u6050','\u6d41\u6c57','\u61a8\u7b11','\u60a0\u95f2','\u594b\u6597','\u5492\u9a82','\u7591\u95ee','\u5618','\u6655','\u75af\u4e86','\u8870','\u9ab7\u9ac5','\u6572\u6253','\u518d\u89c1','\u64e6\u6c57','\u62a0\u9f3b','\u9f13\u638c','\u7cd7\u5927\u4e86','\u574f\u7b11','\u5de6\u54fc\u54fc','\u53f3\u54fc\u54fc','\u54c8\u6b20','\u9119\u89c6','\u59d4\u5c48','\u5feb\u54ed\u4e86','\u9634\u9669','\u4eb2\u4eb2','\u5413','\u53ef\u601c','\u83dc\u5200','\u897f\u74dc','\u5564\u9152','\u7bee\u7403','\u4e52\u4e53','\u5496\u5561','\u996d','\u732a\u5934','\u73ab\u7470','\u51cb\u8c22','\u5634\u5507','\u7231\u5fc3','\u5fc3\u788e','\u86cb\u7cd5','\u95ea\u7535','\u70b8\u5f39','\u5200','\u8db3\u7403','\u74e2\u866b','\u4fbf\u4fbf','\u6708\u4eae','\u592a\u9633','\u793c\u7269','\u62e5\u62b1','\u5f3a','\u5f31','\u63e1\u624b','\u80dc\u5229','\u62b1\u62f3','\u52fe\u5f15','\u62f3\u5934','\u5dee\u52b2','\u7231\u4f60','NO','OK','\u7231\u60c5','\u98de\u543b','\u8df3\u8df3','\u53d1\u6296','\u6004\u706b','\u8f6c\u5708','\u78d5\u5934','\u56de\u5934','\u8df3\u7ef3','\u6295\u964d','\u6fc0\u52a8','\u4e71\u821e','\u732e\u543b','\u5de6\u592a\u6781','\u53f3\u592a\u6781']

/** name, file under public/chat-emotion/new (128x128) */
const HD = [
  ['\u5fae\u7b11', 'wx'], ['\u6487\u5634', 'pz'], ['\u8272', 'se'], ['\u53d1\u5446', 'fd'], ['\u5f97\u610f', 'dy'],
  ['\u6d41\u6cea', 'll'], ['\u5bb3\u7f9e', 'hx'], ['\u95ed\u5634', 'bz'], ['\u7761', 'shui'], ['\u5927\u54ed', 'dk'],
  ['\u5c34\u5c2c', 'gg'], ['\u53d1\u6012', 'fn'], ['\u8c03\u76ae', 'tp'], ['\u5472\u7259', 'cy'], ['\u60ca\u8bb6', 'jy'],
  ['\u96be\u8fc7', 'ng'], ['\u56e7', 'jiong'], ['\u6293\u72c2', 'zk'], ['\u5410', 'tu'], ['\u5077\u7b11', 'tx'],
  ['\u6109\u5feb', 'yk'], ['\u767d\u773c', 'by'], ['\u50b2\u6162', 'am'], ['\u56f0', 'kun'], ['\u60ca\u6050', 'jk'],
  ['\u61a8\u7b11', 'hx2'], ['\u60a0\u95f2', 'yx'], ['\u5492\u9a82', 'zm'], ['\u7591\u95ee', 'yw'], ['\u5618', 'xu'],
  ['\u6655', 'yun'], ['\u8870', 'shuai'], ['\u9ab7\u9ac5', 'kl'], ['\u6572\u6253', 'qd'], ['\u518d\u89c1', 'zj'],
  ['\u64e6\u6c57', 'ch'], ['\u62a0\u9f3b', 'kb'], ['\u9f13\u638c', 'gz'], ['\u574f\u7b11', 'hx3'], ['\u5de6\u54fc\u54fc', 'zhh'],
  ['\u53f3\u54fc\u54fc', 'yhh'], ['\u9119\u89c6', 'bs'], ['\u59d4\u5c48', 'wq'], ['\u5feb\u54ed\u4e86', 'kkl'], ['\u9634\u9669', 'yx2'],
  ['\u4eb2\u4eb2', 'qq'], ['\u53ef\u601c', 'kl2'], ['\u751f\u75c5', 'sb'], ['\u8138\u7ea2', 'lh'], ['\u7834\u6d95\u4e3a\u7b11', 'ptwx'],
  ['\u6050\u60e7', 'kj'], ['\u5931\u671b', 'sw'], ['\u65e0\u8bed', 'wy'], ['\u563f\u54c8', 'hh'], ['\u6342\u8138', 'wl'],
  ['\u5978\u7b11', 'jx'], ['\u673a\u667a', 'jz'], ['\u76b1\u7709', 'zm2'], ['\u8036', 'ye'], ['\u5403\u74dc', 'cg'],
  ['\u52a0\u6cb9', 'jy2'], ['\u6c57', 'han'], ['\u5929\u554a', 'ta'], ['Emm', 'emm'], ['\u793e\u4f1a\u793e\u4f1a', 'shsh'],
  ['\u65fa\u67f4', 'doge'], ['\u597d\u7684', 'hd'], ['\u6253\u8138', 'dl'], ['\u54c7', 'wa'], ['\u7ffb\u767d\u773c', 'fby'],
  ['666', '666'], ['\u8ba9\u6211\u770b\u770b', 'rwkk'], ['\u53f9\u6c14', 'tq'], ['\u82e6\u6da9', 'ks'], ['\u88c2\u5f00', 'lk'],
  ['\u5634\u5507', 'zc'], ['\u7231\u5fc3', 'ax'], ['\u5fc3\u788e', 'xs'], ['\u62e5\u62b1', 'yb'], ['\u5f3a', 'qiang'],
  ['\u5f31', 'ruo'], ['\u63e1\u624b', 'ws'], ['\u80dc\u5229', 'sl'], ['\u62b1\u62f3', 'bq'], ['\u52fe\u5f15', 'gy'],
  ['\u62f3\u5934', 'qt'], ['OK', 'ok'], ['\u5408\u5341', 'hs'], ['\u5564\u9152', 'pj'], ['\u5496\u5561', 'kf'],
  ['\u86cb\u7cd5', 'dg'], ['\u73ab\u7470', 'mg'], ['\u51cb\u8c22', 'dx'], ['\u83dc\u5200', 'cd'], ['\u70b8\u5f39', 'zd'],
  ['\u4fbf\u4fbf', 'bb'], ['\u6708\u4eae', 'yl'], ['\u592a\u9633', 'ty'], ['\u5e86\u795d', 'qz'], ['\u793c\u7269', 'lw'],
  ['\u7ea2\u5305', 'hb'], ['\u767c', 'fa'], ['\u798f', 'fu'], ['\u70df\u82b1', 'yh'], ['\u7206\u7af9', 'bz2'],
  ['\u732a\u5934', 'zt'], ['\u8df3\u8df3', 'tt'], ['\u53d1\u6296', 'fd2'], ['\u8f6c\u5708', 'zq']
]

export const WECHAT_EMOJIS = HD.map(function(row, i) {
  return { id: i, file: row[1], name: row[0], code: '[' + row[0] + ']' }
})

const CODE_MAP = {}
NAMES.forEach(function(name, i) {
  const item = { gifId: i, name: name, code: '[' + name + ']' }
  CODE_MAP[item.code] = item
  CODE_MAP[name] = item
})
HD.forEach(function(row) {
  const item = { file: row[1], name: row[0], code: '[' + row[0] + ']' }
  CODE_MAP[item.code] = item
  CODE_MAP[row[0]] = item
})
CODE_MAP['\u5927\u7b11'] = CODE_MAP['[\u5927\u7b11]'] = CODE_MAP['\u61a8\u7b11']

export function emojiUrl(em) {
  const base = process.env.BASE_URL || '/'
  if (em && em.file) return base + 'chat-emotion/new/' + em.file + '.png'
  const id = em && em.gifId != null ? em.gifId : em
  return base + 'chat-emotion/' + id + '.gif'
}

export function findWechatEmoji(token) {
  if (!token) return null
  return CODE_MAP[token] || CODE_MAP['[' + token + ']'] || null
}

export function splitEmojiParts(text) {
  const s = String(text == null ? '' : text)
  const re = /\[([^\]]+)\]/g
  const parts = []
  let last = 0
  let m
  while ((m = re.exec(s)) !== null) {
    const em = findWechatEmoji('[' + m[1] + ']')
    if (!em) continue
    if (m.index > last) {
      parts.push({ type: 'text', value: s.slice(last, m.index) })
    }
    parts.push({ type: 'emoji', value: em.code, file: em.file, gifId: em.gifId, name: em.name })
    last = m.index + m[0].length
  }
  if (last < s.length) {
    parts.push({ type: 'text', value: s.slice(last) })
  }
  if (!parts.length && s) {
    parts.push({ type: 'text', value: s })
  }
  return parts
}

export function isEmojiOnly(text) {
  const t = String(text || '').trim()
  if (!t) return false
  const parts = splitEmojiParts(t)
  if (!parts.length) return false
  return parts.every(function(p) {
    return p.type === 'emoji' || (p.type === 'text' && !String(p.value).trim())
  })
}
