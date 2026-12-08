import request from '@/utils/request'

// 聊天写接口较频繁，放宽防重复提交窗口（全局默认 1000ms 过严）
const chatWriteHeaders = { interval: 200 }

// 会话列表
export function listConversations() {
  return request({
    url: '/winter-chat/conversation/list',
    method: 'get'
  })
}

// 打开/创建私聊（peer 支持用户ID、登录账号；昵称仅唯一命中时可用）
export function openPrivate(peer) {
  return request({
    url: '/winter-chat/conversation/private',
    method: 'post',
    data: { peer: peer },
    headers: chatWriteHeaders
  })
}

// 找人：用户ID/账号精确，昵称模糊
export function searchChatUsers(keyword) {
  return request({
    url: '/winter-chat/conversation/user/search',
    method: 'get',
    params: { keyword }
  })
}

// 用户名片
export function getChatUserProfile(userId) {
  return request({
    url: '/winter-chat/conversation/user/profile/' + userId,
    method: 'get'
  })
}

// 解析扫码内容
export function resolveQrPayload(payload) {
  return request({
    url: '/winter-chat/conversation/qr/resolve',
    method: 'post',
    data: { payload },
    headers: chatWriteHeaders
  })
}

// 扫码加入群聊
export function joinGroupByScan(conversationId) {
  return request({
    url: '/winter-chat/conversation/group/' + conversationId + '/join',
    method: 'post',
    headers: chatWriteHeaders
  })
}

// 建群
export function createGroup(data) {
  return request({
    url: '/winter-chat/conversation/group',
    method: 'post',
    data: data,
    headers: chatWriteHeaders
  })
}

// 群详情
export function getGroupDetail(conversationId) {
  return request({
    url: '/winter-chat/conversation/group/' + conversationId + '/detail',
    method: 'get'
  })
}

// 邀请入群（members: 用户ID或账号）
export function inviteMembers(conversationId, data) {
  return request({
    url: '/winter-chat/conversation/group/' + conversationId + '/invite',
    method: 'post',
    data: data,
    headers: chatWriteHeaders
  })
}

// 撤销拉人邀请（可传 userIds 按人撤销）
export function revokeInvite(msgId, userIds) {
  return request({
    url: '/winter-chat/conversation/group/invite/revoke/' + msgId,
    method: 'post',
    data: { userIds: userIds || [] },
    headers: chatWriteHeaders
  })
}

// 更新群资料 / 群管理开关
export function updateGroup(conversationId, data) {
  return request({
    url: '/winter-chat/conversation/group/' + conversationId,
    method: 'put',
    data: data,
    headers: chatWriteHeaders
  })
}

// 待确认入群申请
export function listJoinRequests(conversationId) {
  return request({
    url: '/winter-chat/conversation/group/' + conversationId + '/join-requests',
    method: 'get'
  })
}

// 同意入群申请
export function approveJoinRequest(conversationId, requestId) {
  return request({
    url: '/winter-chat/conversation/group/' + conversationId + '/join-requests/' + requestId + '/approve',
    method: 'post',
    headers: chatWriteHeaders
  })
}

// 拒绝入群申请
export function rejectJoinRequest(conversationId, requestId) {
  return request({
    url: '/winter-chat/conversation/group/' + conversationId + '/join-requests/' + requestId + '/reject',
    method: 'post',
    headers: chatWriteHeaders
  })
}

// 修改我在本群的昵称
export function updateMyGroupNickname(conversationId, nickname) {
  return request({
    url: '/winter-chat/conversation/group/' + conversationId + '/my-nickname',
    method: 'put',
    data: { nickname: nickname == null ? '' : nickname },
    headers: chatWriteHeaders
  })
}

// 设置成员角色 admin/member
export function setMemberRole(conversationId, userId, role) {
  return request({
    url: '/winter-chat/conversation/group/' + conversationId + '/member/' + userId + '/role',
    method: 'put',
    data: { role },
    headers: chatWriteHeaders
  })
}

// 踢人
export function kickMember(conversationId, userId) {
  return request({
    url: '/winter-chat/conversation/group/' + conversationId + '/member/' + userId,
    method: 'delete'
  })
}

// 退群
export function quitGroup(conversationId) {
  return request({
    url: '/winter-chat/conversation/group/' + conversationId + '/quit',
    method: 'post',
    headers: chatWriteHeaders
  })
}

// 转让群主
export function transferOwner(conversationId, newOwnerId) {
  return request({
    url: '/winter-chat/conversation/group/' + conversationId + '/transfer/' + newOwnerId,
    method: 'put',
    headers: chatWriteHeaders
  })
}

// 解散群
export function dissolveGroup(conversationId) {
  return request({
    url: '/winter-chat/conversation/group/' + conversationId,
    method: 'delete'
  })
}

// 成员列表（含名片）
export function listMembers(conversationId) {
  return request({
    url: '/winter-chat/conversation/' + conversationId + '/members',
    method: 'get'
  })
}

// 历史消息
export function historyMessages(params) {
  return request({
    url: '/winter-chat/message/history',
    method: 'get',
    params: params
  })
}

// 查找聊天内容
export function searchMessages(params) {
  return request({
    url: '/winter-chat/message/search',
    method: 'get',
    params: params
  })
}

// HTTP 发送（WS 失败兜底）
export function sendMessage(data) {
  return request({
    url: '/winter-chat/message/send',
    method: 'post',
    data: data,
    headers: chatWriteHeaders
  })
}

// 已读：切换会话/收消息时高频触发，关闭防重复提交
export function markRead(conversationId, lastReadMsgId) {
  return request({
    url: '/winter-chat/message/read',
    method: 'put',
    params: { conversationId, lastReadMsgId },
    headers: { repeatSubmit: false }
  })
}

// 撤回
export function recallMessage(msgId) {
  return request({
    url: '/winter-chat/message/recall/' + msgId,
    method: 'post',
    headers: chatWriteHeaders
  })
}

// 会话个人设置：免打扰 / 置顶 / 提醒 / 不显示 / 备注
export function updateConversationSettings(conversationId, data) {
  return request({
    url: '/winter-chat/conversation/' + conversationId + '/settings',
    method: 'put',
    data: data,
    headers: chatWriteHeaders
  })
}

// 标为未读
export function markConversationUnread(conversationId) {
  return request({
    url: '/winter-chat/conversation/' + conversationId + '/unread',
    method: 'put',
    headers: chatWriteHeaders
  })
}

// 删除该聊天（仅自己：清空可见历史 + 不显示）
export function deleteConversationChat(conversationId) {
  return request({
    url: '/winter-chat/conversation/' + conversationId + '/chat',
    method: 'delete'
  })
}

// 清空聊天记录（仅对自己）
export function clearConversationMessages(conversationId) {
  return request({
    url: '/winter-chat/conversation/' + conversationId + '/messages',
    method: 'delete'
  })
}
