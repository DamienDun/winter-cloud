package com.winter.cloud.chat.service;

import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.winter.cloud.chat.config.ChatProperties;
import com.winter.cloud.chat.constant.ChatConstants;
import com.winter.cloud.chat.domain.dto.CreateGroupRequest;
import com.winter.cloud.chat.domain.dto.SendMessageRequest;
import com.winter.cloud.chat.domain.dto.WsEnvelope;
import com.winter.cloud.chat.domain.entity.ChatCsAgent;
import com.winter.cloud.chat.domain.entity.ChatCsTicket;
import com.winter.cloud.chat.domain.entity.ChatImConversation;
import com.winter.cloud.chat.domain.entity.ChatImConversationMember;
import com.winter.cloud.chat.domain.entity.ChatImGroup;
import com.winter.cloud.chat.domain.entity.ChatImGroupJoinRequest;
import com.winter.cloud.chat.domain.entity.ChatImMessage;
import com.winter.cloud.chat.mapper.ChatAgentMapper;
import com.winter.cloud.chat.mapper.ChatTicketMapper;
import com.winter.cloud.chat.mapper.ChatConversationMapper;
import com.winter.cloud.chat.mapper.ChatConversationMemberMapper;
import com.winter.cloud.chat.mapper.ChatGroupJoinRequestMapper;
import com.winter.cloud.chat.mapper.ChatGroupMapper;
import com.winter.cloud.chat.mapper.ChatMessageMapper;
import com.winter.cloud.common.core.constant.SecurityConstants;
import com.winter.cloud.common.core.web.domain.R;
import com.winter.cloud.common.core.exception.ServiceException;
import com.winter.cloud.common.core.utils.StringUtils;
import com.winter.cloud.common.redis.service.RedisService;
import com.winter.cloud.common.security.utils.SecurityUtils;
import com.winter.cloud.system.api.RemoteUserService;
import com.winter.cloud.system.api.domain.SysUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * IM 核心业务：私聊 / 群聊 / 客服
 */
@Service
public class ChatService {

    private final ChatConversationMapper conversationMapper;
    private final ChatConversationMemberMapper memberMapper;
    private final ChatMessageMapper messageMapper;
    private final ChatGroupMapper groupMapper;
    private final ChatGroupJoinRequestMapper joinRequestMapper;
    private final ChatAgentMapper agentMapper;
    private final ChatTicketMapper ticketMapper;
    private final ChatPushService pushService;
    private final ChatProperties chatProperties;
    private final RedisService redisService;
    private final RemoteUserService remoteUserService;

    public ChatService(ChatConversationMapper conversationMapper, ChatConversationMemberMapper memberMapper,
                         ChatMessageMapper messageMapper, ChatGroupMapper groupMapper,
                         ChatGroupJoinRequestMapper joinRequestMapper, ChatAgentMapper agentMapper,
                         ChatTicketMapper ticketMapper, ChatPushService pushService, ChatProperties chatProperties,
                         RedisService redisService, RemoteUserService remoteUserService) {
        this.conversationMapper = conversationMapper;
        this.memberMapper = memberMapper;
        this.messageMapper = messageMapper;
        this.groupMapper = groupMapper;
        this.joinRequestMapper = joinRequestMapper;
        this.agentMapper = agentMapper;
        this.ticketMapper = ticketMapper;
        this.pushService = pushService;
        this.chatProperties = chatProperties;
        this.redisService = redisService;
        this.remoteUserService = remoteUserService;
    }

    public List<Map<String, Object>> listMyConversations() {
        Long userId = SecurityUtils.getUserId();
        List<ChatImConversationMember> members = memberMapper.selectList(new LambdaQueryWrapper<ChatImConversationMember>()
                .eq(ChatImConversationMember::getUserId, userId)
                .and(w -> w.isNull(ChatImConversationMember::getHideFlag).or().eq(ChatImConversationMember::getHideFlag, 0))
                .orderByDesc(ChatImConversationMember::getTopFlag)
                .orderByDesc(ChatImConversationMember::getGmtModified));
        List<Map<String, Object>> result = new ArrayList<>();
        // 批量解析对端昵称，避免会话列表里全是「私聊」
        Map<Long, SysUser> userCache = new HashMap<>();
        for (ChatImConversationMember m : members) {
            ChatImConversation c = conversationMapper.selectById(m.getConversationId());
            if (c == null) {
                continue;
            }
            Map<String, Object> row = new HashMap<>(16);
            row.put("conversation", c);
            row.put("member", m);
            row.put("unread", pushService.getUnread(c.getId(), userId));
            // 微信：会话列表「[有人@我]」+ 定位消息ID
            boolean atMe = pushService.hasAtMe(c.getId(), userId);
            row.put("atMe", atMe);
            if (atMe) {
                Long atMsgId = pushService.getAtMeMsgId(c.getId(), userId);
                if (atMsgId != null) {
                    row.put("atMeMsgId", String.valueOf(atMsgId));
                }
            }
            // 个人设置平铺，方便前端列表/面板直接绑
            row.put("mute", m.getMute() == null ? 0 : m.getMute());
            row.put("foldFlag", m.getFoldFlag() == null ? 0 : m.getFoldFlag());
            row.put("followMemberIds", parseFollowMemberIds(m.getFollowMemberIds()));
            row.put("topFlag", m.getTopFlag() == null ? 0 : m.getTopFlag());
            row.put("remindFlag", m.getRemindFlag() == null ? 0 : m.getRemindFlag());
            row.put("hideFlag", m.getHideFlag() == null ? 0 : m.getHideFlag());
            row.put("showMemberNickname", m.getShowMemberNickname() == null ? 0 : m.getShowMemberNickname());
            row.put("remark", m.getRemark());
            if (ChatConstants.TYPE_GROUP.equals(c.getConvType())) {
                long cnt = memberMapper.selectCount(new LambdaQueryWrapper<ChatImConversationMember>()
                        .eq(ChatImConversationMember::getConversationId, c.getId()));
                row.put("memberCount", cnt);
            }
            if (ChatConstants.TYPE_PRIVATE.equals(c.getConvType()) || ChatConstants.TYPE_CS.equals(c.getConvType())) {
                Long peerId = resolvePeerUserId(c, userId);
                if (peerId != null) {
                    SysUser peer = userCache.computeIfAbsent(peerId, this::findUserById);
                    row.put("peerUserId", peerId);
                    if (peer != null) {
                        // 标题按当前登录用户视角动态返回，不写库（双方看到的对端不同）
                        row.put("peerNickName", peer.getNickName());
                        row.put("peerUserName", peer.getUserName());
                        row.put("peerAvatar", peer.getAvatar());
                    }
                }
            }
            result.add(row);
        }
        // 置顶优先，再按最后消息时间
        result.sort((a, b) -> {
            int topA = Objects.equals(a.get("topFlag"), 1) ? 1 : 0;
            int topB = Objects.equals(b.get("topFlag"), 1) ? 1 : 0;
            if (topA != topB) {
                return topB - topA;
            }
            ChatImConversation ca = (ChatImConversation) a.get("conversation");
            ChatImConversation cb = (ChatImConversation) b.get("conversation");
            Date ta = ca.getLastMsgTime() == null ? ca.getGmtCreate() : ca.getLastMsgTime();
            Date tb = cb.getLastMsgTime() == null ? cb.getGmtCreate() : cb.getLastMsgTime();
            if (ta == null && tb == null) {
                return 0;
            }
            if (ta == null) {
                return 1;
            }
            if (tb == null) {
                return -1;
            }
            return tb.compareTo(ta);
        });
        return result;
    }

    /**
     * 更新当前用户在会话上的个人设置：免打扰 / 折叠 / 关注成员 / 置顶 / 提醒 / 不显示 / 备注
     */
    public ChatImConversationMember updateMySettings(Long conversationId, Integer mute, Integer foldFlag,
                                                     List<Long> followMemberIds, Boolean updateFollowMembers,
                                                     Integer topFlag, Integer remindFlag, Integer hideFlag,
                                                     Boolean updateRemark, String remark,
                                                     Integer showMemberNickname) {
        Long userId = SecurityUtils.getUserId();
        ChatImConversationMember m = requireMember(conversationId, userId);
        ChatImConversation conv = conversationMapper.selectById(conversationId);
        if (mute != null) {
            m.setMute(Objects.equals(mute, 1) ? 1 : 0);
            // 关闭免打扰时同步取消折叠（对齐微信）
            if (!Objects.equals(mute, 1)) {
                m.setFoldFlag(0);
            }
        }
        if (foldFlag != null) {
            if (Objects.equals(foldFlag, 1)) {
                // 折叠依赖免打扰
                m.setMute(1);
                m.setFoldFlag(1);
            } else {
                m.setFoldFlag(0);
            }
        }
        if (Boolean.TRUE.equals(updateFollowMembers)) {
            if (conv == null || !ChatConstants.TYPE_GROUP.equals(conv.getConvType())) {
                throw new ServiceException("仅群聊可设置关注的群成员");
            }
            m.setFollowMemberIds(normalizeFollowMemberIds(conversationId, userId, followMemberIds));
            // 有关注成员时确保免打扰已开，否则入口本就不展示
            if (StringUtils.isNotEmpty(m.getFollowMemberIds()) && !"[]".equals(m.getFollowMemberIds())) {
                m.setMute(1);
            }
        }
        if (topFlag != null) {
            m.setTopFlag(Objects.equals(topFlag, 1) ? 1 : 0);
        }
        if (remindFlag != null) {
            m.setRemindFlag(Objects.equals(remindFlag, 1) ? 1 : 0);
        }
        if (hideFlag != null) {
            m.setHideFlag(Objects.equals(hideFlag, 1) ? 1 : 0);
        }
        if (showMemberNickname != null) {
            m.setShowMemberNickname(Objects.equals(showMemberNickname, 1) ? 1 : 0);
        }
        if (Boolean.TRUE.equals(updateRemark)) {
            String val = remark == null ? "" : remark.trim();
            if (val.length() > 64) {
                throw new ServiceException("备注最多 64 字");
            }
            m.setRemark(val);
        }
        memberMapper.updateById(m);
        return m;
    }

    /** 解析关注成员 JSON → List&lt;Long&gt; */
    private List<Long> parseFollowMemberIds(String raw) {
        if (StringUtils.isEmpty(raw)) {
            return Collections.emptyList();
        }
        try {
            List<Long> ids = JSON.parseArray(raw, Long.class);
            return ids == null ? Collections.emptyList() : ids;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    /** 校验并为当前用户保存关注列表（去重、须为本群成员、不含自己，最多 20 人） */
    private String normalizeFollowMemberIds(Long conversationId, Long selfId, List<Long> followMemberIds) {
        if (followMemberIds == null || followMemberIds.isEmpty()) {
            return "[]";
        }
        Set<Long> memberIds = memberMapper.selectList(new LambdaQueryWrapper<ChatImConversationMember>()
                        .eq(ChatImConversationMember::getConversationId, conversationId)
                        .select(ChatImConversationMember::getUserId))
                .stream()
                .map(ChatImConversationMember::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        LinkedHashSet<Long> cleaned = new LinkedHashSet<>();
        for (Long id : followMemberIds) {
            if (id == null || Objects.equals(id, selfId)) {
                continue;
            }
            if (!memberIds.contains(id)) {
                continue;
            }
            cleaned.add(id);
            if (cleaned.size() >= 20) {
                break;
            }
        }
        return JSON.toJSONString(cleaned);
    }

    /** 修改我在本群的昵称 */
    public ChatImConversationMember updateMyGroupNickname(Long conversationId, String nickname) {
        Long userId = SecurityUtils.getUserId();
        assertGroup(conversationId);
        ChatImConversationMember m = requireMember(conversationId, userId);
        String val = nickname == null ? "" : nickname.trim();
        if (val.length() > 32) {
            throw new ServiceException("群昵称最多 32 字");
        }
        m.setNickname(val);
        memberMapper.updateById(m);
        return m;
    }

    /** 标为未读（微信：退出会话后显示红点） */
    public void markConversationUnread(Long conversationId) {
        Long userId = SecurityUtils.getUserId();
        requireMember(conversationId, userId);
        clearHide(conversationId, userId);
        pushService.markUnread(conversationId, userId);
    }

    /**
     * 删除该聊天（仅自己）：清空本地可见历史 + 不显示；对方不受影响。
     * 有新消息时会自动重新出现在列表。
     */
    @Transactional(rollbackFor = Exception.class)
    public void deleteConversationForMe(Long conversationId) {
        Long userId = SecurityUtils.getUserId();
        requireMember(conversationId, userId);
        clearHistory(conversationId);
        ChatImConversationMember m = requireMember(conversationId, userId);
        m.setHideFlag(1);
        memberMapper.updateById(m);
        pushService.clearUnread(conversationId, userId);
    }

    /** 有新消息时取消「不显示」，让会话回到列表 */
    private void clearHide(Long conversationId, Long userId) {
        ChatImConversationMember m = getMember(conversationId, userId);
        if (m != null && Objects.equals(m.getHideFlag(), 1)) {
            m.setHideFlag(0);
            memberMapper.updateById(m);
        }
    }

    /**
     * 清空聊天记录：仅对本用户生效（抬高 clearBeforeMsgId 水位），不影响对方。
     */
    @Transactional(rollbackFor = Exception.class)
    public void clearHistory(Long conversationId) {
        Long userId = SecurityUtils.getUserId();
        ChatImConversationMember m = requireMember(conversationId, userId);
        Long clearId = 0L;
        ChatImConversation c = conversationMapper.selectById(conversationId);
        if (c != null && c.getLastMsgId() != null) {
            clearId = c.getLastMsgId();
        } else {
            ChatImMessage last = messageMapper.selectOne(new LambdaQueryWrapper<ChatImMessage>()
                    .eq(ChatImMessage::getConversationId, conversationId)
                    .orderByDesc(ChatImMessage::getId)
                    .last("limit 1"));
            if (last != null && last.getId() != null) {
                clearId = last.getId();
            }
        }
        m.setClearBeforeMsgId(clearId);
        memberMapper.updateById(m);
        pushService.clearUnread(conversationId, userId);
    }

    /** 按用户ID或登录账号发起私聊 */
    @Transactional(rollbackFor = Exception.class)
    public ChatImConversation openPrivateByPeer(String peer) {
        Long peerUserId = resolveUserId(peer);
        return openPrivate(peerUserId);
    }

    @Transactional(rollbackFor = Exception.class)
    public ChatImConversation openPrivate(Long peerUserId) {
        Long userId = SecurityUtils.getUserId();
        if (peerUserId == null || peerUserId.equals(userId)) {
            throw new ServiceException("无效的私聊对象");
        }
        String peerKey = peerKey(userId, peerUserId);
        ChatImConversation exist = conversationMapper.selectOne(new LambdaQueryWrapper<ChatImConversation>()
                .eq(ChatImConversation::getPeerKey, peerKey)
                .eq(ChatImConversation::getConvType, ChatConstants.TYPE_PRIVATE)
                .last("limit 1"));
        if (exist != null) {
            ensureMember(exist.getId(), userId, ChatConstants.ROLE_MEMBER);
            ensureMember(exist.getId(), peerUserId, ChatConstants.ROLE_MEMBER);
            return exist;
        }
        ChatImConversation c = new ChatImConversation();
        c.setConvType(ChatConstants.TYPE_PRIVATE);
        c.setPeerKey(peerKey);
        c.setOwnerId(userId);
        c.setTitle("私聊");
        c.setStatus(1);
        conversationMapper.insert(c);
        ensureMember(c.getId(), userId, ChatConstants.ROLE_MEMBER);
        ensureMember(c.getId(), peerUserId, ChatConstants.ROLE_MEMBER);
        return c;
    }

    /** IM 找人：用户ID/账号精确，昵称模糊 */
    public List<Map<String, Object>> searchUsers(String keyword) {
        if (StringUtils.isEmpty(keyword)) {
            return Collections.emptyList();
        }
        R<List<SysUser>> resp = remoteUserService.searchChatUsers(keyword.trim(), SecurityConstants.INNER);
        if (resp == null || resp.getCode() != R.SUCCESS || resp.getData() == null) {
            throw new ServiceException(resp != null && StringUtils.isNotEmpty(resp.getMsg()) ? resp.getMsg() : "查找用户失败");
        }
        Long selfId = SecurityUtils.getUserId();
        List<Map<String, Object>> list = new ArrayList<>();
        for (SysUser u : resp.getData()) {
            if (u == null || u.getUserId() == null || u.getUserId().equals(selfId)) {
                continue;
            }
            list.add(toChatUserCard(u));
        }
        return list;
    }

    /** 查看用户名片（头像点击） */
    public Map<String, Object> getUserProfile(Long targetUserId) {
        if (targetUserId == null) {
            throw new ServiceException("用户不能为空");
        }
        SysUser u = findUserById(targetUserId);
        if (u == null) {
            throw new ServiceException("用户不存在或已停用");
        }
        Map<String, Object> card = toChatUserCard(u);
        card.put("self", targetUserId.equals(SecurityUtils.getUserId()));
        // 用户二维码：扫一扫可发起私聊
        card.put("qrPayload", "winter-im:user:" + targetUserId);
        return card;
    }

    /**
     * 解析扫码内容：winter-im:group:{id} / winter-im:user:{id}
     */
    public Map<String, Object> resolveQrPayload(String payload) {
        if (StringUtils.isEmpty(payload)) {
            throw new ServiceException("二维码内容为空");
        }
        String raw = payload.trim();
        Map<String, Object> view = new HashMap<>(8);
        view.put("payload", raw);
        if (raw.startsWith("winter-im:group:")) {
            Long conversationId;
            try {
                conversationId = Long.valueOf(raw.substring("winter-im:group:".length()).trim());
            } catch (Exception e) {
                throw new ServiceException("无效的群二维码");
            }
            ChatImConversation c = conversationMapper.selectById(conversationId);
            if (c == null || !ChatConstants.TYPE_GROUP.equals(c.getConvType())) {
                throw new ServiceException("群聊不存在");
            }
            if (Objects.equals(c.getStatus(), 0)) {
                throw new ServiceException("群聊已解散");
            }
            ChatImGroup g = groupMapper.selectById(conversationId);
            Long selfId = SecurityUtils.getUserId();
            ChatImConversationMember me = getMember(conversationId, selfId);
            view.put("type", "group");
            view.put("conversationId", String.valueOf(conversationId));
            view.put("title", g != null && StringUtils.isNotEmpty(g.getGroupName()) ? g.getGroupName() : c.getTitle());
            view.put("alreadyMember", me != null);
            boolean inviteConfirm = g != null && Objects.equals(g.getInviteConfirm(), 1);
            view.put("inviteConfirm", inviteConfirm);
            // 非成员且开启邀请确认时，前端展示「申请加入」
            view.put("needApproval", me == null && inviteConfirm);
            boolean pending = me == null && hasPendingJoin(conversationId, selfId);
            view.put("pendingJoin", pending);
            long cnt = memberMapper.selectCount(new LambdaQueryWrapper<ChatImConversationMember>()
                    .eq(ChatImConversationMember::getConversationId, conversationId));
            view.put("memberCount", cnt);
            return view;
        }
        if (raw.startsWith("winter-im:user:")) {
            Long userId;
            try {
                userId = Long.valueOf(raw.substring("winter-im:user:".length()).trim());
            } catch (Exception e) {
                throw new ServiceException("无效的用户二维码");
            }
            if (userId.equals(SecurityUtils.getUserId())) {
                throw new ServiceException("不能扫自己的二维码发起私聊");
            }
            SysUser u = findUserById(userId);
            if (u == null) {
                throw new ServiceException("用户不存在或已停用");
            }
            view.put("type", "user");
            view.put("userId", userId);
            view.put("userName", u.getUserName());
            view.put("nickName", u.getNickName());
            view.put("avatar", u.getAvatar());
            return view;
        }
        throw new ServiceException("无法识别的二维码，请扫描本系统用户/群聊码");
    }

    /** 扫码加入群聊；开启邀请确认时提交申请 */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> joinGroupByScan(Long conversationId) {
        Long userId = SecurityUtils.getUserId();
        assertGroup(conversationId);
        Map<String, Object> result = new HashMap<>(4);
        ChatImConversationMember exist = getMember(conversationId, userId);
        if (exist != null) {
            if (Objects.equals(exist.getHideFlag(), 1)) {
                exist.setHideFlag(0);
                memberMapper.updateById(exist);
            }
            result.put("status", "joined");
            result.put("conversation", conversationMapper.selectById(conversationId));
            return result;
        }
        ChatImGroup g = groupMapper.selectById(conversationId);
        int max = g != null && g.getMaxMembers() != null ? g.getMaxMembers() : 500;
        long cnt = memberMapper.selectCount(new LambdaQueryWrapper<ChatImConversationMember>()
                .eq(ChatImConversationMember::getConversationId, conversationId));
        if (cnt + 1 > max) {
            throw new ServiceException("群人数已满");
        }
        // 开启群聊邀请确认：扫码也需管理员同意
        if (g != null && Objects.equals(g.getInviteConfirm(), 1)) {
            createOrRefreshJoinRequest(conversationId, userId, userId, "scan");
            sendSystemMessage(conversationId, userId,
                    displayUserName(userId) + " 通过扫码申请加入群聊，待管理员确认");
            result.put("status", "pending");
            return result;
        }
        ensureMember(conversationId, userId, ChatConstants.ROLE_MEMBER);
        sendSystemMessage(conversationId, userId, displayUserName(userId) + " 通过扫码加入了群聊");
        result.put("status", "joined");
        result.put("conversation", conversationMapper.selectById(conversationId));
        return result;
    }

    private Map<String, Object> toChatUserCard(SysUser u) {
        Map<String, Object> row = new HashMap<>(8);
        row.put("userId", u.getUserId());
        row.put("userName", u.getUserName());
        row.put("nickName", u.getNickName());
        row.put("avatar", u.getAvatar());
        row.put("sex", u.getSex());
        if (u.getDept() != null) {
            row.put("deptName", u.getDept().getDeptName());
        }
        return row;
    }

    /**
     * 个人名片消息：用服务端用户资料覆盖 extra，content 存展示名。
     * cardUserId 以字符串落库，避免前端雪花 ID 精度丢失。
     */
    private void enrichCardExtra(Map<String, Object> extra, ChatImMessage msg) {
        Object rawId = extra.get("cardUserId");
        if (rawId == null) {
            rawId = extra.get("userId");
        }
        if (rawId == null || StringUtils.isEmpty(String.valueOf(rawId))) {
            throw new ServiceException("请选择要发送的名片");
        }
        Long cardUserId;
        try {
            cardUserId = Long.valueOf(String.valueOf(rawId).trim());
        } catch (Exception e) {
            throw new ServiceException("名片用户无效");
        }
        SysUser u = findUserById(cardUserId);
        if (u == null) {
            throw new ServiceException("名片用户不存在或已停用");
        }
        extra.put("cardUserId", String.valueOf(cardUserId));
        extra.put("userId", String.valueOf(cardUserId));
        extra.put("userName", u.getUserName());
        extra.put("nickName", u.getNickName());
        extra.put("avatar", u.getAvatar());
        extra.put("sex", u.getSex());
        if (u.getDept() != null) {
            extra.put("deptName", u.getDept().getDeptName());
        }
        String title = StringUtils.isNotEmpty(u.getNickName()) ? u.getNickName() : u.getUserName();
        if (StringUtils.isEmpty(title)) {
            title = "用户" + cardUserId;
        }
        msg.setContent(title);
    }

    /**
     * 合并转发：校验并裁剪记录条目，content 存标题。
     */
    @SuppressWarnings("unchecked")
    private void enrichMergeExtra(Map<String, Object> extra, ChatImMessage msg) {
        Object rawItems = extra.get("items");
        if (!(rawItems instanceof List) || ((List<?>) rawItems).isEmpty()) {
            throw new ServiceException("请选择要合并转发的聊天记录");
        }
        List<?> src = (List<?>) rawItems;
        if (src.size() > 50) {
            throw new ServiceException("合并转发最多 50 条");
        }
        List<Map<String, Object>> items = new ArrayList<>(src.size());
        for (Object row : src) {
            if (!(row instanceof Map)) {
                continue;
            }
            Map<String, Object> srcMap = (Map<String, Object>) row;
            Map<String, Object> one = new HashMap<>(12);
            String ct = String.valueOf(srcMap.getOrDefault("contentType", ChatConstants.CONTENT_TEXT));
            if (ChatConstants.CONTENT_SYSTEM.equals(ct)) {
                continue;
            }
            one.put("contentType", ct);
            Object content = srcMap.get("content");
            one.put("content", content == null ? "" : String.valueOf(content));
            Object senderName = srcMap.get("senderName");
            one.put("senderName", senderName == null ? "" : String.valueOf(senderName));
            if (srcMap.get("senderId") != null) {
                one.put("senderId", String.valueOf(srcMap.get("senderId")));
            }
            if (srcMap.get("msgId") != null) {
                one.put("msgId", String.valueOf(srcMap.get("msgId")));
            }
            if (srcMap.get("time") != null) {
                one.put("time", String.valueOf(srcMap.get("time")));
            }
            // 文件/图片/名片等附加字段
            if (srcMap.get("fileName") != null) {
                one.put("fileName", String.valueOf(srcMap.get("fileName")));
            }
            if (srcMap.get("cardUserId") != null) {
                one.put("cardUserId", String.valueOf(srcMap.get("cardUserId")));
            }
            if (srcMap.get("nickName") != null) {
                one.put("nickName", String.valueOf(srcMap.get("nickName")));
            }
            if (srcMap.get("userName") != null) {
                one.put("userName", String.valueOf(srcMap.get("userName")));
            }
            if (srcMap.get("avatar") != null) {
                one.put("avatar", String.valueOf(srcMap.get("avatar")));
            }
            items.add(one);
        }
        if (items.isEmpty()) {
            throw new ServiceException("没有可转发的聊天记录");
        }
        String title = extra.get("mergeTitle") == null ? null : String.valueOf(extra.get("mergeTitle")).trim();
        if (StringUtils.isEmpty(title)) {
            title = "群聊的聊天记录";
        }
        if (title.length() > 64) {
            title = title.substring(0, 64);
        }
        extra.put("mergeTitle", title);
        extra.put("items", items);
        extra.put("itemCount", items.size());
        msg.setContent(title);
    }

    @Transactional(rollbackFor = Exception.class)
    public ChatImConversation createGroup(CreateGroupRequest req) {
        Long userId = SecurityUtils.getUserId();
        if (StringUtils.isEmpty(req.getGroupName())) {
            throw new ServiceException("群名称不能为空");
        }
        ChatImConversation c = new ChatImConversation();
        c.setConvType(ChatConstants.TYPE_GROUP);
        c.setTitle(req.getGroupName());
        c.setOwnerId(userId);
        c.setStatus(1);
        conversationMapper.insert(c);

        ChatImGroup g = new ChatImGroup();
        g.setId(c.getId());
        g.setGroupName(req.getGroupName());
        g.setAnnouncement(req.getAnnouncement());
        g.setMaxMembers(500);
        g.setMuteAll(0);
        g.setInviteConfirm(0);
        g.setOnlyAdminRename(1);
        groupMapper.insert(g);

        ensureMember(c.getId(), userId, ChatConstants.ROLE_OWNER);
        Set<Long> members = new LinkedHashSet<>();
        if (req.getMemberIds() != null) {
            members.addAll(req.getMemberIds());
        }
        if (req.getMembers() != null) {
            for (String key : req.getMembers()) {
                members.add(resolveUserId(key));
            }
        }
        members.remove(userId);
        for (Long mid : members) {
            ensureMember(c.getId(), mid, ChatConstants.ROLE_MEMBER);
        }
        String creator = displayUserName(userId);
        sendSystemMessage(c.getId(), userId, creator + " 创建了群聊「" + req.getGroupName() + "」", null);
        if (!members.isEmpty()) {
            List<Long> invitedIds = new ArrayList<>(members);
            List<String> names = new ArrayList<>();
            for (Long mid : invitedIds) {
                names.add(displayUserName(mid));
            }
            Map<String, Object> extra = buildInviteExtra(invitedIds, names);
            sendSystemMessage(c.getId(), userId,
                    creator + " 邀请 " + String.join("、", names) + " 加入了群聊", extra);
        }
        return c;
    }

    /**
     * 将「用户ID / 登录账号 / 昵称」解析为 userId
     */
    private Long resolveUserId(String peer) {
        if (StringUtils.isEmpty(peer)) {
            throw new ServiceException("请输入用户ID、账号或昵称");
        }
        String key = peer.trim();
        List<Map<String, Object>> found = searchUsers(key);
        if (found.isEmpty()) {
            throw new ServiceException("未找到用户：" + key);
        }
        // 纯数字优先精确匹配 ID；再账号精确；昵称仅唯一命中时采用，否则取精确项优先后的第一条
        if (key.matches("\\d+")) {
            for (Map<String, Object> row : found) {
                if (String.valueOf(row.get("userId")).equals(key)) {
                    return Long.valueOf(String.valueOf(row.get("userId")));
                }
            }
        }
        for (Map<String, Object> row : found) {
            if (key.equalsIgnoreCase(String.valueOf(row.get("userName")))) {
                return Long.valueOf(String.valueOf(row.get("userId")));
            }
        }
        if (found.size() > 1) {
            throw new ServiceException("匹配到多名用户，请用用户ID或账号精确发起");
        }
        return Long.valueOf(String.valueOf(found.get(0).get("userId")));
    }

    /**
     * 群详情：资料 + 成员名片 + 当前用户权限（微信群权限模型）
     */
    public Map<String, Object> getGroupDetail(Long conversationId) {
        Long userId = SecurityUtils.getUserId();
        ChatImConversation c = conversationMapper.selectById(conversationId);
        if (c == null || !ChatConstants.TYPE_GROUP.equals(c.getConvType())) {
            throw new ServiceException("不是群会话");
        }
        ChatImConversationMember me = requireMember(conversationId, userId);
        ChatImGroup g = groupMapper.selectById(conversationId);
        List<Map<String, Object>> members = listMemberCards(conversationId);
        boolean isOwner = ChatConstants.ROLE_OWNER.equals(me.getMemberRole());
        boolean isAdmin = isOwner || ChatConstants.ROLE_ADMIN.equals(me.getMemberRole());

        boolean onlyAdminRename = g == null || g.getOnlyAdminRename() == null || Objects.equals(g.getOnlyAdminRename(), 1);
        Map<String, Object> perms = new HashMap<>(12);
        // 微信默认：普通成员也可拉人
        perms.put("canInvite", true);
        perms.put("canKick", isAdmin);
        perms.put("canEditInfo", isAdmin);
        // 改名：受「仅群主/管理员可修改群聊名称」开关控制
        perms.put("canRename", onlyAdminRename ? isAdmin : true);
        perms.put("canMuteAll", isAdmin);
        perms.put("canManageGroup", isAdmin);
        perms.put("canSetAdmin", isOwner);
        perms.put("canTransfer", isOwner);
        perms.put("canDissolve", isOwner);
        // 群主也可退群：自动按规则转让群主后再退出
        perms.put("canQuit", true);

        Map<String, Object> view = new HashMap<>(8);
        view.put("conversation", c);
        view.put("group", g);
        view.put("myRole", me.getMemberRole());
        view.put("myNickname", me.getNickname());
        view.put("showMemberNickname", me.getShowMemberNickname() == null ? 0 : me.getShowMemberNickname());
        view.put("memberCount", members.size());
        view.put("members", members);
        view.put("perms", perms);
        // 群二维码内容：扫一扫可入群
        view.put("qrPayload", "winter-im:group:" + conversationId);
        if (isAdmin) {
            view.put("pendingJoins", listPendingJoinCards(conversationId));
        }
        return view;
    }

    /**
     * 邀请入群：成员均可。
     * 开启「群聊邀请确认」且操作者非群主/管理员时，仅提交申请待确认。
     */
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> inviteMembers(Long conversationId, List<Long> userIds, List<String> members) {
        ChatImConversationMember op = requireMember(conversationId, SecurityUtils.getUserId());
        assertGroup(conversationId);
        Set<Long> ids = new LinkedHashSet<>();
        if (userIds != null) {
            ids.addAll(userIds);
        }
        if (members != null) {
            for (String key : members) {
                if (StringUtils.isNotEmpty(key)) {
                    ids.add(resolveUserId(key));
                }
            }
        }
        ids.remove(null);
        Map<String, Object> result = new HashMap<>(4);
        result.put("joinedCount", 0);
        result.put("pendingCount", 0);
        if (ids.isEmpty()) {
            return result;
        }
        ChatImGroup g = groupMapper.selectById(conversationId);
        int max = g != null && g.getMaxMembers() != null ? g.getMaxMembers() : 500;
        long exist = memberMapper.selectCount(new LambdaQueryWrapper<ChatImConversationMember>()
                .eq(ChatImConversationMember::getConversationId, conversationId));
        if (exist + ids.size() > max) {
            throw new ServiceException("超过群人数上限 " + max);
        }
        Long opId = SecurityUtils.getUserId();
        boolean isAdmin = ChatConstants.ROLE_OWNER.equals(op.getMemberRole())
                || ChatConstants.ROLE_ADMIN.equals(op.getMemberRole());
        boolean needConfirm = g != null && Objects.equals(g.getInviteConfirm(), 1) && !isAdmin;

        List<Long> addedIds = new ArrayList<>();
        List<String> addedNames = new ArrayList<>();
        List<Long> pendingIds = new ArrayList<>();
        List<String> pendingNames = new ArrayList<>();
        for (Long uid : ids) {
            if (uid == null || uid.equals(opId)) {
                continue;
            }
            ChatImConversationMember old = getMember(conversationId, uid);
            if (old != null) {
                continue;
            }
            if (needConfirm) {
                createOrRefreshJoinRequest(conversationId, uid, opId, "invite");
                pendingIds.add(uid);
                pendingNames.add(displayUserName(uid));
            } else {
                ensureMember(conversationId, uid, ChatConstants.ROLE_MEMBER);
                // 已入群则清掉同人待审申请
                markJoinApproved(conversationId, uid);
                addedIds.add(uid);
                addedNames.add(displayUserName(uid));
            }
        }
        if (!addedIds.isEmpty()) {
            Map<String, Object> extra = buildInviteExtra(addedIds, addedNames);
            sendSystemMessage(conversationId, opId,
                    displayUserName(opId) + " 邀请 " + String.join("、", addedNames) + " 加入了群聊", extra);
        }
        if (!pendingIds.isEmpty()) {
            sendSystemMessage(conversationId, opId,
                    displayUserName(opId) + " 邀请 " + String.join("、", pendingNames) + " 入群，待管理员确认");
        }
        result.put("joinedCount", addedIds.size());
        result.put("pendingCount", pendingIds.size());
        return result;
    }

    /**
     * 撤销拉人：邀请人在时限内可按人撤销（多人邀请时前端传入选中的 userIds）。
     *
     * @param targetUserIds 要撤销的被邀请人；空则表示撤销当前仍可撤销的全部剩余人员
     */
    @Transactional(rollbackFor = Exception.class)
    public ChatImMessage revokeInvite(Long msgId, List<Long> targetUserIds) {
        Long userId = SecurityUtils.getUserId();
        ChatImMessage msg = messageMapper.selectById(msgId);
        if (msg == null) {
            throw new ServiceException("消息不存在");
        }
        if (!ChatConstants.CONTENT_SYSTEM.equals(msg.getContentType())) {
            throw new ServiceException("不是可撤销的邀请消息");
        }
        if (!userId.equals(msg.getSenderId())) {
            throw new ServiceException("只能撤销自己发起的邀请");
        }
        requireMember(msg.getConversationId(), userId);
        assertGroup(msg.getConversationId());
        Map<String, Object> extra = parseExtraMap(msg.getExtraJson());
        if (!"invite".equals(String.valueOf(extra.get("sysType")))) {
            throw new ServiceException("不是可撤销的邀请消息");
        }
        if (Boolean.TRUE.equals(extra.get("revoked")) || "true".equals(String.valueOf(extra.get("revoked")))) {
            throw new ServiceException("邀请已全部撤销");
        }
        if (msg.getGmtCreate() != null) {
            long diff = (System.currentTimeMillis() - msg.getGmtCreate().getTime()) / 1000;
            long window = chatProperties.getRecallWindowSeconds();
            Object win = extra.get("revokeWindowSeconds");
            if (win != null) {
                try {
                    window = Long.parseLong(String.valueOf(win));
                } catch (Exception ignored) {
                    // keep default
                }
            }
            if (diff > window) {
                throw new ServiceException("已超过撤销时限");
            }
        }
        List<Long> invitedIds = parseLongList(extra.get("invitedUserIds"));
        List<Long> alreadyRevoked = parseLongList(extra.get("revokedUserIds"));
        Set<Long> alreadySet = new LinkedHashSet<>(alreadyRevoked);
        // 尚未撤销的被邀请人
        List<Long> remainIds = new ArrayList<>();
        for (Long uid : invitedIds) {
            if (uid != null && !alreadySet.contains(uid)) {
                remainIds.add(uid);
            }
        }
        if (remainIds.isEmpty()) {
            throw new ServiceException("邀请已全部撤销");
        }
        // 指定撤销对象；未传则撤销全部剩余
        Set<Long> wantSet;
        if (targetUserIds == null || targetUserIds.isEmpty()) {
            wantSet = new LinkedHashSet<>(remainIds);
        } else {
            wantSet = new LinkedHashSet<>();
            for (Long uid : targetUserIds) {
                if (uid != null && remainIds.contains(uid)) {
                    wantSet.add(uid);
                }
            }
            if (wantSet.isEmpty()) {
                throw new ServiceException("请选择要撤销的成员");
            }
        }
        List<Long> revokedIds = new ArrayList<>();
        List<String> revokedNames = new ArrayList<>();
        for (Long uid : wantSet) {
            if (uid.equals(userId)) {
                continue;
            }
            ChatImConversationMember target = getMember(msg.getConversationId(), uid);
            if (target == null) {
                // 已不在群：仍记入已撤销，避免「撤销」入口一直可点
                alreadySet.add(uid);
                revokedIds.add(uid);
                revokedNames.add(resolveInviteName(extra, invitedIds, uid));
                continue;
            }
            // 仅移出仍为普通成员的账号，避免误伤已升管理员/群主
            if (!ChatConstants.ROLE_MEMBER.equals(target.getMemberRole())) {
                continue;
            }
            memberMapper.physicalDeleteById(target.getId());
            alreadySet.add(uid);
            revokedIds.add(uid);
            revokedNames.add(resolveInviteName(extra, invitedIds, uid));
            pushService.clearUnread(msg.getConversationId(), uid);
        }
        if (revokedNames.isEmpty()) {
            throw new ServiceException("没有可撤销的成员（可能已退群或角色已变更）");
        }
        List<Long> revokedList = new ArrayList<>(alreadySet);
        extra.put("revokedUserIds", revokedList);
        extra.put("revokedAt", System.currentTimeMillis());

        // 剩余仍算「有效邀请」的人
        List<Long> stillIds = new ArrayList<>();
        List<String> stillNames = new ArrayList<>();
        for (Long uid : invitedIds) {
            if (uid == null || alreadySet.contains(uid)) {
                continue;
            }
            stillIds.add(uid);
            stillNames.add(resolveInviteName(extra, invitedIds, uid));
        }
        boolean allDone = stillIds.isEmpty();
        extra.put("revoked", allDone);
        if (allDone) {
            msg.setContent(displayUserName(userId) + " 撤销了对 " + String.join("、", revokedNames) + " 的邀请");
        } else {
            // 部分撤销：更新邀请文案为剩余成员，并保留撤销入口
            msg.setContent(displayUserName(userId) + " 邀请 " + String.join("、", stillNames) + " 加入了群聊");
            // 同步剩余名单，方便前端勾选
            extra.put("activeInvitedUserIds", stillIds);
            extra.put("activeInvitedNames", stillNames);
        }
        msg.setExtraJson(JSON.toJSONString(extra));
        messageMapper.updateById(msg);

        // 同步会话摘要
        conversationMapper.update(null, new LambdaUpdateWrapper<ChatImConversation>()
                .eq(ChatImConversation::getId, msg.getConversationId())
                .set(ChatImConversation::getLastMsgId, msg.getId())
                .set(ChatImConversation::getLastMsgContent, msg.getContent())
                .set(ChatImConversation::getLastMsgTime, new Date()));

        List<Long> memberIds = memberMapper.selectList(new LambdaQueryWrapper<ChatImConversationMember>()
                        .eq(ChatImConversationMember::getConversationId, msg.getConversationId()))
                .stream().map(ChatImConversationMember::getUserId).collect(Collectors.toList());
        WsEnvelope env = new WsEnvelope();
        env.setType("INVITE_REVOKE");
        env.setMsgId(msg.getId());
        env.setConversationId(msg.getConversationId());
        env.setMessage(msg);
        String payload = JSON.toJSONString(env);
        for (Long uid : memberIds) {
            pushService.deliver(uid, payload);
        }
        // 被移出的人也通知一下，前端可刷新会话列表
        for (Long uid : revokedIds) {
            if (!memberIds.contains(uid)) {
                pushService.deliver(uid, payload);
            }
        }
        return msg;
    }

    private Map<String, Object> buildInviteExtra(List<Long> invitedIds, List<String> invitedNames) {
        Map<String, Object> extra = new HashMap<>(6);
        extra.put("sysType", "invite");
        extra.put("invitedUserIds", invitedIds);
        if (invitedNames != null) {
            extra.put("invitedNames", invitedNames);
        }
        extra.put("revokeWindowSeconds", chatProperties.getRecallWindowSeconds());
        return extra;
    }

    /** 按邀请名单解析展示名；缺省再查用户名 */
    private String resolveInviteName(Map<String, Object> extra, List<Long> invitedIds, Long userId) {
        if (userId == null) {
            return "";
        }
        List<String> names = parseStringList(extra == null ? null : extra.get("invitedNames"));
        if (invitedIds != null && names != null && !names.isEmpty()) {
            int idx = invitedIds.indexOf(userId);
            if (idx >= 0 && idx < names.size() && StringUtils.isNotEmpty(names.get(idx))) {
                return names.get(idx);
            }
        }
        return displayUserName(userId);
    }

    private List<String> parseStringList(Object raw) {
        List<String> list = new ArrayList<>();
        if (raw == null) {
            return list;
        }
        if (raw instanceof Collection) {
            for (Object o : (Collection<?>) raw) {
                if (o != null && StringUtils.isNotEmpty(String.valueOf(o))) {
                    list.add(String.valueOf(o));
                }
            }
            return list;
        }
        String s = String.valueOf(raw).trim();
        if (s.isEmpty()) {
            return list;
        }
        if (s.startsWith("[")) {
            try {
                List<?> arr = JSON.parseArray(s);
                if (arr != null) {
                    for (Object o : arr) {
                        if (o != null && StringUtils.isNotEmpty(String.valueOf(o))) {
                            list.add(String.valueOf(o));
                        }
                    }
                }
                return list;
            } catch (Exception ignored) {
                // fall through
            }
        }
        for (String part : s.split("[,，、]")) {
            if (StringUtils.isNotEmpty(part.trim())) {
                list.add(part.trim());
            }
        }
        return list;
    }

    private Map<String, Object> parseExtraMap(String extraJson) {
        Map<String, Object> extra = new HashMap<>(8);
        if (StringUtils.isEmpty(extraJson)) {
            return extra;
        }
        try {
            Map<?, ?> old = JSON.parseObject(extraJson, Map.class);
            if (old != null) {
                for (Map.Entry<?, ?> e : old.entrySet()) {
                    if (e.getKey() != null) {
                        extra.put(String.valueOf(e.getKey()), e.getValue());
                    }
                }
            }
        } catch (Exception ignored) {
            // ignore
        }
        return extra;
    }

    private List<Long> parseLongList(Object raw) {
        List<Long> list = new ArrayList<>();
        if (!(raw instanceof Collection)) {
            return list;
        }
        for (Object o : (Collection<?>) raw) {
            if (o == null) {
                continue;
            }
            try {
                list.add(Long.valueOf(String.valueOf(o)));
            } catch (Exception ignored) {
                // skip
            }
        }
        return list;
    }

    @Transactional(rollbackFor = Exception.class)
    public void kickMember(Long conversationId, Long targetUserId) {
        Long opId = SecurityUtils.getUserId();
        ChatImConversationMember op = requireMember(conversationId, opId);
        assertGroup(conversationId);
        if (!ChatConstants.ROLE_OWNER.equals(op.getMemberRole()) && !ChatConstants.ROLE_ADMIN.equals(op.getMemberRole())) {
            throw new ServiceException("无权限移除成员");
        }
        if (opId.equals(targetUserId)) {
            throw new ServiceException("不能移除自己，请使用退群");
        }
        ChatImConversationMember target = getMember(conversationId, targetUserId);
        if (target == null) {
            return;
        }
        // 微信：管理员不能移除群主/其他管理员
        if (ChatConstants.ROLE_OWNER.equals(target.getMemberRole())) {
            throw new ServiceException("不能移除群主");
        }
        if (ChatConstants.ROLE_ADMIN.equals(target.getMemberRole()) && !ChatConstants.ROLE_OWNER.equals(op.getMemberRole())) {
            throw new ServiceException("管理员不能移除其他管理员");
        }
        // 物理删除，避免软删后 uk_conv_user 导致无法重新拉人
        memberMapper.physicalDeleteById(target.getId());
        sendSystemMessage(conversationId, opId,
                displayUserName(opId) + " 将 " + displayUserName(targetUserId) + " 移出了群聊");
    }

    /**
     * 退出群聊。若当前是群主：
     * 1）还有其他管理员 → 随机一名管理员接任群主；
     * 2）无管理员 → 按进群先后（joinTime，其次成员记录 id）最早者接任；
     * 3）群内仅剩自己 → 直接解散。
     */
    @Transactional(rollbackFor = Exception.class)
    public void quitGroup(Long conversationId) {
        Long userId = SecurityUtils.getUserId();
        ChatImConversationMember m = requireMember(conversationId, userId);
        assertGroup(conversationId);

        if (ChatConstants.ROLE_OWNER.equals(m.getMemberRole())) {
            List<ChatImConversationMember> others = memberMapper.selectList(new LambdaQueryWrapper<ChatImConversationMember>()
                    .eq(ChatImConversationMember::getConversationId, conversationId)
                    .ne(ChatImConversationMember::getUserId, userId));
            if (others.isEmpty()) {
                // 仅剩群主一人，退群等同解散
                dissolveGroup(conversationId);
                return;
            }
            Long newOwnerId = pickSuccessorOwner(others);
            ChatImConversationMember successor = others.stream()
                    .filter(x -> Objects.equals(x.getUserId(), newOwnerId))
                    .findFirst()
                    .orElseThrow(() -> new ServiceException("找不到接任群主"));
            // 先转让再退群；系统消息须在仍是成员时发送
            m.setMemberRole(ChatConstants.ROLE_MEMBER);
            memberMapper.updateById(m);
            successor.setMemberRole(ChatConstants.ROLE_OWNER);
            memberMapper.updateById(successor);
            ChatImConversation c = conversationMapper.selectById(conversationId);
            if (c != null) {
                c.setOwnerId(newOwnerId);
                conversationMapper.updateById(c);
            }
            sendSystemMessage(conversationId, userId,
                    displayUserName(userId) + " 将群主转让给了 " + displayUserName(newOwnerId));
            sendSystemMessage(conversationId, userId, displayUserName(userId) + " 退出了群聊");
            memberMapper.physicalDeleteById(m.getId());
            pushService.clearUnread(conversationId, userId);
            pushService.clearAtMe(conversationId, userId);
            return;
        }

        // 普通成员/管理员：先发系统消息再删成员，避免 requireMember 失败
        sendSystemMessage(conversationId, userId, displayUserName(userId) + " 退出了群聊");
        memberMapper.physicalDeleteById(m.getId());
        pushService.clearUnread(conversationId, userId);
        pushService.clearAtMe(conversationId, userId);
    }

    /**
     * 群主退群时挑选接任者：优先随机管理员，否则按进群先后最早者。
     */
    private Long pickSuccessorOwner(List<ChatImConversationMember> others) {
        List<ChatImConversationMember> admins = others.stream()
                .filter(x -> ChatConstants.ROLE_ADMIN.equals(x.getMemberRole()))
                .collect(Collectors.toList());
        if (!admins.isEmpty()) {
            return admins.get(ThreadLocalRandom.current().nextInt(admins.size())).getUserId();
        }
        return others.stream()
                .sorted(Comparator
                        .comparing(ChatImConversationMember::getJoinTime, Comparator.nullsLast(Date::compareTo))
                        .thenComparing(ChatImConversationMember::getId, Comparator.nullsLast(Long::compareTo)))
                .map(ChatImConversationMember::getUserId)
                .filter(Objects::nonNull)
                .findFirst()
                .orElseThrow(() -> new ServiceException("没有可接任的成员"));
    }

    @Transactional(rollbackFor = Exception.class)
    public void transferOwner(Long conversationId, Long newOwnerId) {
        Long userId = SecurityUtils.getUserId();
        ChatImConversationMember owner = requireMember(conversationId, userId);
        assertGroup(conversationId);
        if (!ChatConstants.ROLE_OWNER.equals(owner.getMemberRole())) {
            throw new ServiceException("仅群主可转让");
        }
        if (userId.equals(newOwnerId)) {
            throw new ServiceException("不能转让给自己");
        }
        ChatImConversationMember target = requireMember(conversationId, newOwnerId);
        owner.setMemberRole(ChatConstants.ROLE_MEMBER);
        target.setMemberRole(ChatConstants.ROLE_OWNER);
        memberMapper.updateById(owner);
        memberMapper.updateById(target);
        ChatImConversation c = conversationMapper.selectById(conversationId);
        c.setOwnerId(newOwnerId);
        conversationMapper.updateById(c);
        sendSystemMessage(conversationId, userId,
                displayUserName(userId) + " 将群主转让给了 " + displayUserName(newOwnerId));
    }

    /** 设置/取消管理员：仅群主 */
    @Transactional(rollbackFor = Exception.class)
    public void setMemberRole(Long conversationId, Long targetUserId, String role) {
        Long userId = SecurityUtils.getUserId();
        ChatImConversationMember owner = requireMember(conversationId, userId);
        assertGroup(conversationId);
        if (!ChatConstants.ROLE_OWNER.equals(owner.getMemberRole())) {
            throw new ServiceException("仅群主可设置管理员");
        }
        if (userId.equals(targetUserId)) {
            throw new ServiceException("不能修改自己的角色");
        }
        if (!ChatConstants.ROLE_ADMIN.equals(role) && !ChatConstants.ROLE_MEMBER.equals(role)) {
            throw new ServiceException("角色仅支持 admin/member");
        }
        ChatImConversationMember target = requireMember(conversationId, targetUserId);
        if (ChatConstants.ROLE_OWNER.equals(target.getMemberRole())) {
            throw new ServiceException("不能修改群主角色");
        }
        target.setMemberRole(role);
        memberMapper.updateById(target);
        String tip = ChatConstants.ROLE_ADMIN.equals(role)
                ? displayUserName(userId) + " 将 " + displayUserName(targetUserId) + " 设为管理员"
                : displayUserName(userId) + " 取消了 " + displayUserName(targetUserId) + " 的管理员";
        sendSystemMessage(conversationId, userId, tip);
    }

    /**
     * 修改群名称/公告/全员禁言/群管理开关。
     * 改名受 onlyAdminRename 控制；其余管理项需群主/管理员。
     */
    @Transactional(rollbackFor = Exception.class)
    public ChatImGroup updateGroup(Long conversationId, String groupName, String announcement, Integer muteAll,
                                   Integer inviteConfirm, Integer onlyAdminRename) {
        assertGroup(conversationId);
        ChatImGroup g = groupMapper.selectById(conversationId);
        if (g == null) {
            throw new ServiceException("群不存在");
        }
        Long userId = SecurityUtils.getUserId();
        ChatImConversationMember me = requireMember(conversationId, userId);
        boolean isAdmin = ChatConstants.ROLE_OWNER.equals(me.getMemberRole())
                || ChatConstants.ROLE_ADMIN.equals(me.getMemberRole());
        boolean onlyAdmin = g.getOnlyAdminRename() == null || Objects.equals(g.getOnlyAdminRename(), 1);

        if (StringUtils.isNotEmpty(groupName) && !groupName.equals(g.getGroupName())) {
            if (onlyAdmin && !isAdmin) {
                throw new ServiceException("仅群主/管理员可修改群聊名称");
            }
            g.setGroupName(groupName);
            ChatImConversation c = conversationMapper.selectById(conversationId);
            c.setTitle(groupName);
            conversationMapper.updateById(c);
            sendSystemMessage(conversationId, userId, displayUserName(userId) + " 修改群名为「" + groupName + "」");
        }
        if (announcement != null && !Objects.equals(announcement, g.getAnnouncement())) {
            if (!isAdmin) {
                throw new ServiceException("需要群主或管理员权限");
            }
            g.setAnnouncement(announcement);
            sendSystemMessage(conversationId, userId, displayUserName(userId)
                    + (StringUtils.isEmpty(announcement) ? " 清空了群公告" : " 更新了群公告"));
        }
        if (muteAll != null && !Objects.equals(muteAll, g.getMuteAll())) {
            if (!isAdmin) {
                throw new ServiceException("需要群主或管理员权限");
            }
            g.setMuteAll(muteAll);
            sendSystemMessage(conversationId, userId, displayUserName(userId)
                    + (Objects.equals(muteAll, 1) ? " 开启了全员禁言" : " 关闭了全员禁言"));
        }
        if (inviteConfirm != null && !Objects.equals(inviteConfirm, g.getInviteConfirm())) {
            if (!isAdmin) {
                throw new ServiceException("需要群主或管理员权限");
            }
            g.setInviteConfirm(Objects.equals(inviteConfirm, 1) ? 1 : 0);
            sendSystemMessage(conversationId, userId, displayUserName(userId)
                    + (Objects.equals(g.getInviteConfirm(), 1) ? " 开启了群聊邀请确认" : " 关闭了群聊邀请确认"));
        }
        if (onlyAdminRename != null && !Objects.equals(onlyAdminRename, g.getOnlyAdminRename())) {
            if (!isAdmin) {
                throw new ServiceException("需要群主或管理员权限");
            }
            g.setOnlyAdminRename(Objects.equals(onlyAdminRename, 1) ? 1 : 0);
            sendSystemMessage(conversationId, userId, displayUserName(userId)
                    + (Objects.equals(g.getOnlyAdminRename(), 1)
                    ? " 开启了「仅群主/管理员可修改群聊名称」"
                    : " 关闭了「仅群主/管理员可修改群聊名称」"));
        }
        groupMapper.updateById(g);
        return g;
    }

    /** 待确认入群申请列表（群主/管理员） */
    public List<Map<String, Object>> listPendingJoinRequests(Long conversationId) {
        assertGroupAdmin(conversationId);
        return listPendingJoinCards(conversationId);
    }

    /** 同意入群申请 */
    @Transactional(rollbackFor = Exception.class)
    public void approveJoinRequest(Long conversationId, Long requestId) {
        assertGroupAdmin(conversationId);
        ChatImGroupJoinRequest req = joinRequestMapper.selectById(requestId);
        if (req == null || !Objects.equals(req.getConversationId(), conversationId)) {
            throw new ServiceException("申请不存在");
        }
        if (!"pending".equals(req.getStatus())) {
            throw new ServiceException("申请已处理");
        }
        Long userId = req.getUserId();
        if (getMember(conversationId, userId) == null) {
            ChatImGroup g = groupMapper.selectById(conversationId);
            int max = g != null && g.getMaxMembers() != null ? g.getMaxMembers() : 500;
            long cnt = memberMapper.selectCount(new LambdaQueryWrapper<ChatImConversationMember>()
                    .eq(ChatImConversationMember::getConversationId, conversationId));
            if (cnt + 1 > max) {
                throw new ServiceException("群人数已满");
            }
            ensureMember(conversationId, userId, ChatConstants.ROLE_MEMBER);
        }
        req.setStatus("approved");
        joinRequestMapper.updateById(req);
        // 同人其他待审一并关闭
        markJoinApproved(conversationId, userId);
        Long opId = SecurityUtils.getUserId();
        sendSystemMessage(conversationId, opId,
                displayUserName(opId) + " 同意 " + displayUserName(userId) + " 加入群聊");
    }

    /** 拒绝入群申请 */
    @Transactional(rollbackFor = Exception.class)
    public void rejectJoinRequest(Long conversationId, Long requestId) {
        assertGroupAdmin(conversationId);
        ChatImGroupJoinRequest req = joinRequestMapper.selectById(requestId);
        if (req == null || !Objects.equals(req.getConversationId(), conversationId)) {
            throw new ServiceException("申请不存在");
        }
        if (!"pending".equals(req.getStatus())) {
            throw new ServiceException("申请已处理");
        }
        req.setStatus("rejected");
        joinRequestMapper.updateById(req);
        Long opId = SecurityUtils.getUserId();
        sendSystemMessage(conversationId, opId,
                displayUserName(opId) + " 拒绝了 " + displayUserName(req.getUserId()) + " 的入群申请");
    }

    /** 解散群：仅群主 */
    @Transactional(rollbackFor = Exception.class)
    public void dissolveGroup(Long conversationId) {
        Long userId = SecurityUtils.getUserId();
        ChatImConversationMember me = requireMember(conversationId, userId);
        assertGroup(conversationId);
        if (!ChatConstants.ROLE_OWNER.equals(me.getMemberRole())) {
            throw new ServiceException("仅群主可解散群聊");
        }
        sendSystemMessage(conversationId, userId, displayUserName(userId) + " 解散了群聊");
        // 解散后成员物理清理，避免软删残留占住唯一键
        List<ChatImConversationMember> allMembers = memberMapper.selectList(new LambdaQueryWrapper<ChatImConversationMember>()
                .eq(ChatImConversationMember::getConversationId, conversationId));
        for (ChatImConversationMember row : allMembers) {
            memberMapper.physicalDeleteById(row.getId());
        }
        groupMapper.deleteById(conversationId);
        ChatImConversation c = conversationMapper.selectById(conversationId);
        if (c != null) {
            c.setStatus(0);
            c.setTitle((c.getTitle() == null ? "群聊" : c.getTitle()) + "(已解散)");
            conversationMapper.updateById(c);
        }
    }

    public List<Map<String, Object>> listMemberCards(Long conversationId) {
        requireMember(conversationId, SecurityUtils.getUserId());
        List<ChatImConversationMember> list = memberMapper.selectList(new LambdaQueryWrapper<ChatImConversationMember>()
                .eq(ChatImConversationMember::getConversationId, conversationId)
                .orderByAsc(ChatImConversationMember::getId));
        // 群主 > 管理员 > 成员
        list.sort((a, b) -> Integer.compare(roleWeight(a.getMemberRole()), roleWeight(b.getMemberRole())));
        List<Map<String, Object>> cards = new ArrayList<>();
        Map<Long, SysUser> cache = new HashMap<>();
        for (ChatImConversationMember m : list) {
            Map<String, Object> row = new HashMap<>(8);
            row.put("userId", m.getUserId());
            row.put("memberRole", m.getMemberRole());
            row.put("nickname", m.getNickname());
            row.put("joinTime", m.getJoinTime());
            SysUser u = cache.computeIfAbsent(m.getUserId(), this::findUserById);
            if (u != null) {
                row.put("userName", u.getUserName());
                row.put("nickName", u.getNickName());
                row.put("avatar", u.getAvatar());
                row.put("sex", u.getSex());
            }
            cards.add(row);
        }
        return cards;
    }

    private int roleWeight(String role) {
        if (ChatConstants.ROLE_OWNER.equals(role)) {
            return 0;
        }
        if (ChatConstants.ROLE_ADMIN.equals(role)) {
            return 1;
        }
        return 2;
    }

    private String displayUserName(Long userId) {
        SysUser u = findUserById(userId);
        if (u == null) {
            return "用户" + userId;
        }
        return StringUtils.isNotEmpty(u.getNickName()) ? u.getNickName() : u.getUserName();
    }

    public Map<String, Object> history(Long conversationId, Long beforeMsgId, Integer limit) {
        Long userId = SecurityUtils.getUserId();
        ChatImConversationMember me = requireMember(conversationId, userId);
        int size = limit == null || limit <= 0 || limit > 100 ? 20 : limit;
        LambdaQueryWrapper<ChatImMessage> q = new LambdaQueryWrapper<ChatImMessage>()
                .eq(ChatImMessage::getConversationId, conversationId)
                .orderByDesc(ChatImMessage::getId)
                .last("limit " + size);
        if (beforeMsgId != null && beforeMsgId > 0) {
            q.lt(ChatImMessage::getId, beforeMsgId);
        }
        // 尊重本用户「清空聊天记录」水位
        Long clearBefore = me.getClearBeforeMsgId();
        if (clearBefore != null && clearBefore > 0) {
            q.gt(ChatImMessage::getId, clearBefore);
        }
        List<ChatImMessage> list = messageMapper.selectList(q);
        // 返回正序
        list.sort((a, b) -> Long.compare(a.getId(), b.getId()));
        List<ChatImConversationMember> members = memberMapper.selectList(new LambdaQueryWrapper<ChatImConversationMember>()
                .eq(ChatImConversationMember::getConversationId, conversationId));
        fillPeerRead(list, members, userId);
        enrichSenderProfiles(list, conversationId, members);
        List<Map<String, Object>> reads = new ArrayList<>();
        for (ChatImConversationMember member : members) {
            if (member.getUserId() == null || member.getUserId().equals(userId)) {
                continue;
            }
            Map<String, Object> row = new HashMap<>(2);
            row.put("userId", member.getUserId());
            // 用字符串避免雪花 ID 在前端丢精度
            row.put("lastReadMsgId", member.getLastReadMsgId() == null ? "0" : String.valueOf(member.getLastReadMsgId()));
            reads.add(row);
        }
        Map<String, Object> view = new HashMap<>(2);
        view.put("messages", list);
        view.put("reads", reads);
        view.put("showMemberNickname", me.getShowMemberNickname() == null ? 0 : me.getShowMemberNickname());
        return view;
    }

    /** 填充发送者头像/昵称/群昵称，供前端正确展示 */
    private void enrichSenderProfiles(List<ChatImMessage> list, Long conversationId,
                                      List<ChatImConversationMember> members) {
        if (list == null || list.isEmpty()) {
            return;
        }
        Map<Long, ChatImConversationMember> memberMap = new HashMap<>();
        if (members != null) {
            for (ChatImConversationMember m : members) {
                if (m.getUserId() != null) {
                    memberMap.put(m.getUserId(), m);
                }
            }
        }
        Map<Long, SysUser> userCache = new HashMap<>();
        for (ChatImMessage msg : list) {
            enrichOneSender(msg, memberMap, userCache);
        }
    }

    private void enrichOneSender(ChatImMessage msg, Map<Long, ChatImConversationMember> memberMap,
                                 Map<Long, SysUser> userCache) {
        if (msg == null || msg.getSenderId() == null) {
            return;
        }
        SysUser u = userCache.computeIfAbsent(msg.getSenderId(), this::findUserById);
        if (u != null) {
            msg.setSenderAvatar(u.getAvatar());
            msg.setSenderNickName(u.getNickName());
            msg.setSenderUserName(u.getUserName());
        }
        ChatImConversationMember mm = memberMap != null ? memberMap.get(msg.getSenderId()) : null;
        if (mm != null && StringUtils.isNotEmpty(mm.getNickname())) {
            msg.setSenderGroupNickname(mm.getNickname());
        }
    }

    /**
     * 查找聊天内容：仅检索当前用户参与的会话；可限定单个会话。
     */
    public List<Map<String, Object>> searchMessages(String keyword, Long conversationId, Integer limit) {
        if (StringUtils.isEmpty(keyword) || StringUtils.isEmpty(keyword.trim())) {
            return Collections.emptyList();
        }
        String kw = keyword.trim();
        if (kw.length() > 64) {
            kw = kw.substring(0, 64);
        }
        Long userId = SecurityUtils.getUserId();
        List<Long> convIds;
        if (conversationId != null) {
            requireMember(conversationId, userId);
            convIds = Collections.singletonList(conversationId);
        } else {
            List<ChatImConversationMember> mine = memberMapper.selectList(new LambdaQueryWrapper<ChatImConversationMember>()
                    .eq(ChatImConversationMember::getUserId, userId)
                    .select(ChatImConversationMember::getConversationId));
            convIds = mine.stream().map(ChatImConversationMember::getConversationId)
                    .filter(Objects::nonNull).distinct().collect(Collectors.toList());
        }
        if (convIds.isEmpty()) {
            return Collections.emptyList();
        }
        int size = limit == null || limit <= 0 || limit > 50 ? 30 : limit;
        // 会话过多时分批，避免 IN 过长
        List<ChatImMessage> matched = new ArrayList<>();
        for (int i = 0; i < convIds.size() && matched.size() < size; i += 200) {
            List<Long> batch = convIds.subList(i, Math.min(i + 200, convIds.size()));
            int remain = size - matched.size();
            LambdaQueryWrapper<ChatImMessage> mq = new LambdaQueryWrapper<ChatImMessage>()
                    .in(ChatImMessage::getConversationId, batch)
                    .eq(ChatImMessage::getMsgStatus, ChatConstants.MSG_NORMAL)
                    .eq(ChatImMessage::getContentType, ChatConstants.CONTENT_TEXT)
                    .like(ChatImMessage::getContent, kw)
                    .orderByDesc(ChatImMessage::getId)
                    .last("limit " + remain);
            // 单会话搜索时套用清空水位；全局搜索在组装时再过滤
            if (conversationId != null) {
                ChatImConversationMember me = getMember(conversationId, userId);
                if (me != null && me.getClearBeforeMsgId() != null && me.getClearBeforeMsgId() > 0) {
                    mq.gt(ChatImMessage::getId, me.getClearBeforeMsgId());
                }
            }
            List<ChatImMessage> part = messageMapper.selectList(mq);
            if (part != null) {
                matched.addAll(part);
            }
        }
        // 全局搜索：按各会话清空水位过滤
        if (conversationId == null && !matched.isEmpty()) {
            Map<Long, Long> clearMap = new HashMap<>();
            List<ChatImConversationMember> mineMembers = memberMapper.selectList(new LambdaQueryWrapper<ChatImConversationMember>()
                    .eq(ChatImConversationMember::getUserId, userId)
                    .in(ChatImConversationMember::getConversationId, convIds));
            for (ChatImConversationMember mm : mineMembers) {
                if (mm.getClearBeforeMsgId() != null && mm.getClearBeforeMsgId() > 0) {
                    clearMap.put(mm.getConversationId(), mm.getClearBeforeMsgId());
                }
            }
            if (!clearMap.isEmpty()) {
                matched.removeIf(msg -> {
                    Long water = clearMap.get(msg.getConversationId());
                    return water != null && msg.getId() != null && msg.getId() <= water;
                });
            }
        }
        // 会话标题缓存（按当前用户视角）
        Map<Long, String> titleCache = new HashMap<>();
        Map<Long, SysUser> userCache = new HashMap<>();
        List<Map<String, Object>> result = new ArrayList<>();
        for (ChatImMessage msg : matched) {
            Map<String, Object> row = new HashMap<>(8);
            row.put("id", String.valueOf(msg.getId()));
            row.put("conversationId", String.valueOf(msg.getConversationId()));
            row.put("senderId", msg.getSenderId());
            row.put("content", msg.getContent());
            row.put("gmtCreate", msg.getGmtCreate());
            String title = titleCache.computeIfAbsent(msg.getConversationId(), cid -> {
                ChatImConversation c = conversationMapper.selectById(cid);
                if (c == null) {
                    return "会话";
                }
                if (ChatConstants.TYPE_GROUP.equals(c.getConvType())) {
                    return StringUtils.isNotEmpty(c.getTitle()) ? c.getTitle() : "群聊";
                }
                Long peerId = resolvePeerUserId(c, userId);
                if (peerId != null) {
                    SysUser peer = userCache.computeIfAbsent(peerId, this::findUserById);
                    if (peer != null) {
                        return StringUtils.isNotEmpty(peer.getNickName()) ? peer.getNickName() : peer.getUserName();
                    }
                }
                return StringUtils.isNotEmpty(c.getTitle()) ? c.getTitle() : "私聊";
            });
            row.put("convTitle", title);
            SysUser sender = userCache.computeIfAbsent(msg.getSenderId(), this::findUserById);
            if (sender != null) {
                row.put("senderNickName", sender.getNickName());
                row.put("senderUserName", sender.getUserName());
            }
            result.add(row);
        }
        return result;
    }

    /**
     * 给我发出的消息标上对方已读进度。私聊/客服看对方游标，群聊看其余成员游标。
     */
    private void fillPeerRead(List<ChatImMessage> list, List<ChatImConversationMember> members, Long userId) {
        List<Long> cursors = new ArrayList<>();
        for (ChatImConversationMember member : members) {
            if (member.getUserId() == null || member.getUserId().equals(userId)) {
                continue;
            }
            cursors.add(member.getLastReadMsgId() == null ? 0L : member.getLastReadMsgId());
        }
        int peerCount = cursors.size();
        for (ChatImMessage msg : list) {
            if (msg.getId() == null || !userId.equals(msg.getSenderId())) {
                continue;
            }
            if ("system".equals(msg.getContentType()) || Objects.equals(msg.getMsgStatus(), ChatConstants.MSG_RECALLED)) {
                continue;
            }
            int read = 0;
            for (Long cursor : cursors) {
                if (cursor >= msg.getId()) {
                    read++;
                }
            }
            msg.setPeerCount(peerCount);
            msg.setReadCount(read);
            msg.setPeerRead(peerCount > 0 && read == peerCount);
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public ChatImMessage send(SendMessageRequest req) {
        Long userId = SecurityUtils.getUserId();
        return sendInternal(userId, req);
    }

    /**
     * WS / HTTP 共用发送逻辑
     */
    @Transactional(rollbackFor = Exception.class)
    public ChatImMessage sendInternal(Long userId, SendMessageRequest req) {
        if (req == null || req.getConversationId() == null) {
            throw new ServiceException("会话不能为空");
        }
        String contentType = StringUtils.isEmpty(req.getContentType()) ? ChatConstants.CONTENT_TEXT : req.getContentType();
        boolean isCard = ChatConstants.CONTENT_CARD.equals(contentType);
        boolean isMerge = ChatConstants.CONTENT_MERGE.equals(contentType);
        if (!isCard && !isMerge && StringUtils.isEmpty(req.getContent()) && StringUtils.isEmpty(req.getExtraJson())) {
            throw new ServiceException("消息内容不能为空");
        }
        checkRate(userId);
        ChatImConversation conv = conversationMapper.selectById(req.getConversationId());
        if (conv == null || Objects.equals(conv.getStatus(), 0)) {
            throw new ServiceException("会话不存在或已关闭");
        }
        requireMember(req.getConversationId(), userId);
        if (ChatConstants.TYPE_GROUP.equals(conv.getConvType())) {
            ChatImGroup g = groupMapper.selectById(conv.getId());
            if (g != null && Objects.equals(g.getMuteAll(), 1)) {
                ChatImConversationMember m = getMember(conv.getId(), userId);
                if (m != null && !ChatConstants.ROLE_OWNER.equals(m.getMemberRole())
                        && !ChatConstants.ROLE_ADMIN.equals(m.getMemberRole())) {
                    throw new ServiceException("全员禁言中");
                }
            }
        }
        // 幂等
        if (StringUtils.isNotEmpty(req.getClientMsgId())) {
            ChatImMessage old = messageMapper.selectOne(new LambdaQueryWrapper<ChatImMessage>()
                    .eq(ChatImMessage::getConversationId, req.getConversationId())
                    .eq(ChatImMessage::getSenderId, userId)
                    .eq(ChatImMessage::getClientMsgId, req.getClientMsgId())
                    .last("limit 1"));
            if (old != null) {
                return old;
            }
        }
        ChatImMessage msg = new ChatImMessage();
        msg.setConversationId(req.getConversationId());
        msg.setSenderId(userId);
        msg.setContentType(contentType);
        msg.setContent(req.getContent());
        msg.setClientMsgId(StringUtils.isEmpty(req.getClientMsgId()) ? null : req.getClientMsgId());
        msg.setMsgStatus(ChatConstants.MSG_NORMAL);
        Map<String, Object> extra = new HashMap<>(4);
        if (StringUtils.isNotEmpty(req.getExtraJson())) {
            try {
                Map<?, ?> parsed = JSON.parseObject(req.getExtraJson(), Map.class);
                if (parsed != null) {
                    for (Map.Entry<?, ?> e : parsed.entrySet()) {
                        extra.put(String.valueOf(e.getKey()), e.getValue());
                    }
                }
            } catch (Exception ignored) {
                extra.put("raw", req.getExtraJson());
            }
        }
        // 个人名片：服务端回填真实资料，避免前端伪造
        if (isCard) {
            enrichCardExtra(extra, msg);
        }
        // 合并转发：规范化聊天记录条目
        if (isMerge) {
            enrichMergeExtra(extra, msg);
        }
        // 推送前先取成员，便于校验 @ 目标与 @所有人
        List<ChatImConversationMember> enrichMembers = memberMapper.selectList(new LambdaQueryWrapper<ChatImConversationMember>()
                .eq(ChatImConversationMember::getConversationId, conv.getId()));
        Set<Long> memberIds = enrichMembers.stream()
                .map(ChatImConversationMember::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<Long> mentionTargets = resolveMentionTargets(conv, userId, req, memberIds, enrichMembers);
        boolean mentionAll = Boolean.TRUE.equals(req.getMentionAll())
                && ChatConstants.TYPE_GROUP.equals(conv.getConvType());
        if (mentionAll) {
            extra.put("mentionAll", true);
        }
        if (!mentionTargets.isEmpty()) {
            extra.put("mentionUserIds", mentionTargets);
        }
        if (!extra.isEmpty()) {
            msg.setExtraJson(JSON.toJSONString(extra));
        }
        messageMapper.insert(msg);
        // 推送前补齐发送者头像/昵称，避免群聊全员同一默认头像
        Map<Long, ChatImConversationMember> enrichMap = new HashMap<>();
        for (ChatImConversationMember em : enrichMembers) {
            if (em.getUserId() != null) {
                enrichMap.put(em.getUserId(), em);
            }
        }
        enrichOneSender(msg, enrichMap, new HashMap<>());

        String summary = msg.getContent();
        if (summary != null && summary.length() > 200) {
            summary = summary.substring(0, 200);
        }
        if (ChatConstants.CONTENT_IMAGE.equals(msg.getContentType())) {
            summary = "[图片]";
        } else if (ChatConstants.CONTENT_FILE.equals(msg.getContentType())) {
            summary = "[文件]";
        } else if (ChatConstants.CONTENT_CARD.equals(msg.getContentType())) {
            summary = "[个人名片]" + (StringUtils.isEmpty(msg.getContent()) ? "" : " " + msg.getContent());
        } else if (ChatConstants.CONTENT_MERGE.equals(msg.getContentType())) {
            summary = "[聊天记录]";
        }
        conversationMapper.update(null, new LambdaUpdateWrapper<ChatImConversation>()
                .eq(ChatImConversation::getId, conv.getId())
                .set(ChatImConversation::getLastMsgId, msg.getId())
                .set(ChatImConversation::getLastMsgContent, summary)
                .set(ChatImConversation::getLastMsgTime, new Date()));

        List<Long> userIds = enrichMembers.stream().map(ChatImConversationMember::getUserId).collect(Collectors.toList());
        for (Long uid : userIds) {
            if (!uid.equals(userId)) {
                // 新消息：取消对方「不显示」，并累加未读
                clearHide(conv.getId(), uid);
                pushService.incrUnread(conv.getId(), uid);
            }
        }
        pushService.incrMsgMetric();
        // 普通消息排除发送者（前端发送成功后本地已 append）；系统消息需推给本人，
        // 否则拉人/踢人等经群面板操作时，操作者聊天框收不到刷新。
        Long excludePushUserId = ChatConstants.CONTENT_SYSTEM.equals(contentType) ? null : userId;
        if (userIds.size() >= chatProperties.getAsyncFanoutThreshold()) {
            pushService.asyncFanout(userIds, msg, excludePushUserId);
        } else {
            pushService.pushMessageToUsers(userIds, msg, excludePushUserId);
        }
        // @ 提醒：会话列表「有人@我」+ 单独推送提示
        if (!mentionTargets.isEmpty()) {
            String tipText = mentionAll ? (displayUserName(userId) + " @了所有人")
                    : (displayUserName(userId) + " @了你");
            for (Long mid : mentionTargets) {
                if (mid == null || mid.equals(userId)) {
                    continue;
                }
                pushService.markAtMe(conv.getId(), mid, msg.getId());
                WsEnvelope tip = new WsEnvelope();
                tip.setType("SYSTEM");
                tip.setConversationId(conv.getId());
                tip.setContent(tipText);
                tip.setMsgId(msg.getId());
                Map<String, Object> tipData = new HashMap<>(4);
                tipData.put("mention", true);
                tipData.put("mentionAll", mentionAll);
                tipData.put("msgId", String.valueOf(msg.getId()));
                tip.setData(tipData);
                pushService.pushEnvelopeToUser(mid, tip);
            }
        }
        return msg;
    }

    /**
     * 解析 @ 目标：校验为本群成员；mentionAll 时需群主/管理员，展开为全员（不含自己）。
     */
    private List<Long> resolveMentionTargets(ChatImConversation conv, Long senderId, SendMessageRequest req,
                                            Set<Long> memberIds, List<ChatImConversationMember> members) {
        LinkedHashSet<Long> targets = new LinkedHashSet<>();
        boolean group = ChatConstants.TYPE_GROUP.equals(conv.getConvType());
        if (Boolean.TRUE.equals(req.getMentionAll())) {
            if (!group) {
                throw new ServiceException("仅群聊支持@所有人");
            }
            ChatImConversationMember me = null;
            for (ChatImConversationMember m : members) {
                if (senderId.equals(m.getUserId())) {
                    me = m;
                    break;
                }
            }
            if (me == null || (!ChatConstants.ROLE_OWNER.equals(me.getMemberRole())
                    && !ChatConstants.ROLE_ADMIN.equals(me.getMemberRole()))) {
                throw new ServiceException("仅群主/管理员可@所有人");
            }
            for (Long uid : memberIds) {
                if (uid != null && !uid.equals(senderId)) {
                    targets.add(uid);
                }
            }
            return new ArrayList<>(targets);
        }
        if (req.getMentionUserIds() == null || req.getMentionUserIds().isEmpty()) {
            return new ArrayList<>();
        }
        for (Long mid : req.getMentionUserIds()) {
            if (mid == null || mid.equals(senderId)) {
                continue;
            }
            if (group && !memberIds.contains(mid)) {
                continue;
            }
            targets.add(mid);
        }
        return new ArrayList<>(targets);
    }

    @Transactional(rollbackFor = Exception.class)
    public ChatImMessage recall(Long msgId) {
        Long userId = SecurityUtils.getUserId();
        ChatImMessage msg = messageMapper.selectById(msgId);
        if (msg == null) {
            throw new ServiceException("消息不存在");
        }
        if (!userId.equals(msg.getSenderId()) && !SecurityUtils.isAdmin(userId)) {
            throw new ServiceException("只能撤回自己的消息");
        }
        requireMember(msg.getConversationId(), userId);
        if (msg.getGmtCreate() != null) {
            long diff = (System.currentTimeMillis() - msg.getGmtCreate().getTime()) / 1000;
            if (diff > chatProperties.getRecallWindowSeconds()) {
                throw new ServiceException("已超过撤回时限");
            }
        }
        // 撤回前把原文存进 extraJson，供发送方「重新编辑」（微信同款）
        Map<String, Object> extra = new HashMap<>(8);
        if (StringUtils.isNotEmpty(msg.getExtraJson())) {
            try {
                Map<?, ?> old = JSON.parseObject(msg.getExtraJson(), Map.class);
                if (old != null) {
                    for (Map.Entry<?, ?> e : old.entrySet()) {
                        if (e.getKey() != null) {
                            extra.put(String.valueOf(e.getKey()), e.getValue());
                        }
                    }
                }
            } catch (Exception ignored) {
                // ignore broken extra
            }
        }
        extra.put("recalledContent", msg.getContent());
        extra.put("recalledContentType", msg.getContentType());
        extra.put("recalledAt", System.currentTimeMillis());
        msg.setExtraJson(JSON.toJSONString(extra));
        msg.setMsgStatus(ChatConstants.MSG_RECALLED);
        msg.setContent("消息已撤回");
        messageMapper.updateById(msg);
        List<Long> userIds = memberMapper.selectList(new LambdaQueryWrapper<ChatImConversationMember>()
                        .eq(ChatImConversationMember::getConversationId, msg.getConversationId()))
                .stream().map(ChatImConversationMember::getUserId).collect(Collectors.toList());
        WsEnvelope env = new WsEnvelope();
        env.setType("RECALL");
        env.setMsgId(msg.getId());
        env.setConversationId(msg.getConversationId());
        env.setMessage(msg);
        String payload = JSON.toJSONString(env);
        for (Long uid : userIds) {
            pushService.deliver(uid, payload);
        }
        return msg;
    }

    public void markRead(Long conversationId, Long lastReadMsgId) {
        Long userId = SecurityUtils.getUserId();
        ChatImConversationMember m = requireMember(conversationId, userId);
        boolean advanced = false;
        if (lastReadMsgId != null && (m.getLastReadMsgId() == null || lastReadMsgId > m.getLastReadMsgId())) {
            m.setLastReadMsgId(lastReadMsgId);
            memberMapper.updateById(m);
            advanced = true;
        }
        pushService.clearUnread(conversationId, userId);
        // 进入会话阅读后，清除「有人@我」列表提示
        pushService.clearAtMe(conversationId, userId);
        // 已读游标前移后通知会话内其他人，发送方据此显示「已读」
        if (advanced) {
            List<Long> userIds = memberMapper.selectList(new LambdaQueryWrapper<ChatImConversationMember>()
                            .eq(ChatImConversationMember::getConversationId, conversationId))
                    .stream().map(ChatImConversationMember::getUserId).collect(Collectors.toList());
            WsEnvelope env = new WsEnvelope();
            env.setType("READ");
            env.setConversationId(conversationId);
            env.setLastReadMsgId(lastReadMsgId);
            Map<String, Object> data = new HashMap<>(2);
            data.put("userId", userId);
            data.put("lastReadMsgId", String.valueOf(lastReadMsgId));
            env.setData(data);
            String payload = JSON.toJSONString(env);
            for (Long uid : userIds) {
                if (uid != null && !uid.equals(userId)) {
                    pushService.deliver(uid, payload);
                }
            }
        }
    }

    public void typing(Long conversationId, Long fromUserId) {
        requireMember(conversationId, fromUserId);
        List<Long> userIds = memberMapper.selectList(new LambdaQueryWrapper<ChatImConversationMember>()
                        .eq(ChatImConversationMember::getConversationId, conversationId))
                .stream().map(ChatImConversationMember::getUserId).collect(Collectors.toList());
        WsEnvelope env = new WsEnvelope();
        env.setType("TYPING");
        env.setConversationId(conversationId);
        Map<String, Object> data = new HashMap<>(2);
        data.put("userId", fromUserId);
        env.setData(data);
        String payload = JSON.toJSONString(env);
        for (Long uid : userIds) {
            if (!uid.equals(fromUserId)) {
                pushService.deliver(uid, payload);
            }
        }
    }

    // -------------------- 客服 --------------------

    @Transactional(rollbackFor = Exception.class)
    public ChatCsAgent upsertMyAgent(String agentName, String skillGroup, Integer maxSessions) {
        Long userId = SecurityUtils.getUserId();
        ChatCsAgent agent = agentMapper.selectOne(new LambdaQueryWrapper<ChatCsAgent>()
                .eq(ChatCsAgent::getUserId, userId).last("limit 1"));
        if (agent == null) {
            agent = new ChatCsAgent();
            agent.setUserId(userId);
            agent.setAgentName(StringUtils.isEmpty(agentName) ? SecurityUtils.getUsername() : agentName);
            agent.setSkillGroup(StringUtils.isEmpty(skillGroup) ? "default" : skillGroup);
            agent.setMaxSessions(maxSessions == null ? 5 : maxSessions);
            agent.setAgentStatus(ChatConstants.AGENT_OFFLINE);
            agentMapper.insert(agent);
        } else {
            if (StringUtils.isNotEmpty(agentName)) {
                agent.setAgentName(agentName);
            }
            if (StringUtils.isNotEmpty(skillGroup)) {
                agent.setSkillGroup(skillGroup);
            }
            if (maxSessions != null) {
                agent.setMaxSessions(maxSessions);
            }
            agentMapper.updateById(agent);
        }
        return agent;
    }

    public ChatCsAgent updateAgentStatus(String status) {
        Long userId = SecurityUtils.getUserId();
        ChatCsAgent agent = agentMapper.selectOne(new LambdaQueryWrapper<ChatCsAgent>()
                .eq(ChatCsAgent::getUserId, userId).last("limit 1"));
        if (agent == null) {
            agent = upsertMyAgent(null, "default", 5);
        }
        agent.setAgentStatus(status);
        agentMapper.updateById(agent);
        if (ChatConstants.AGENT_ONLINE.equals(status)) {
            tryAssignQueued(agent.getSkillGroup());
        }
        return agent;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> startCs(String skillGroup) {
        Long visitorId = SecurityUtils.getUserId();
        String group = StringUtils.isEmpty(skillGroup) ? "default" : skillGroup;
        // 已有进行中工单
        ChatCsTicket exist = ticketMapper.selectOne(new LambdaQueryWrapper<ChatCsTicket>()
                .eq(ChatCsTicket::getVisitorId, visitorId)
                .in(ChatCsTicket::getTicketStatus, ChatConstants.TICKET_QUEUING, ChatConstants.TICKET_SERVING)
                .orderByDesc(ChatCsTicket::getId)
                .last("limit 1"));
        if (exist != null) {
            Map<String, Object> map = new HashMap<>(4);
            map.put("ticket", exist);
            map.put("conversation", conversationMapper.selectById(exist.getConversationId()));
            return map;
        }
        ChatImConversation c = new ChatImConversation();
        c.setConvType(ChatConstants.TYPE_CS);
        c.setTitle("客服咨询");
        c.setOwnerId(visitorId);
        c.setStatus(1);
        conversationMapper.insert(c);
        ensureMember(c.getId(), visitorId, ChatConstants.ROLE_VISITOR);

        ChatCsTicket ticket = new ChatCsTicket();
        ticket.setConversationId(c.getId());
        ticket.setVisitorId(visitorId);
        ticket.setSkillGroup(group);
        ticket.setTicketStatus(ChatConstants.TICKET_QUEUING);
        ticket.setQueueTime(new Date());
        ticketMapper.insert(ticket);

        redisService.redisTemplate.opsForList().rightPush(ChatConstants.REDIS_CS_QUEUE + group, String.valueOf(ticket.getId()));
        sendSystemMessage(c.getId(), visitorId, "已进入排队，请稍候…");
        tryAssignQueued(group);

        Map<String, Object> map = new HashMap<>(4);
        map.put("ticket", ticketMapper.selectById(ticket.getId()));
        map.put("conversation", c);
        return map;
    }

    @Transactional(rollbackFor = Exception.class)
    public ChatCsTicket acceptTicket(Long ticketId) {
        Long agentUserId = SecurityUtils.getUserId();
        ChatCsAgent agent = agentMapper.selectOne(new LambdaQueryWrapper<ChatCsAgent>()
                .eq(ChatCsAgent::getUserId, agentUserId).last("limit 1"));
        if (agent == null || ChatConstants.AGENT_OFFLINE.equals(agent.getAgentStatus())) {
            throw new ServiceException("请先上线坐席");
        }
        ChatCsTicket ticket = ticketMapper.selectById(ticketId);
        if (ticket == null || !ChatConstants.TICKET_QUEUING.equals(ticket.getTicketStatus())) {
            throw new ServiceException("工单不可接取");
        }
        bindAgentToTicket(ticket, agentUserId);
        return ticketMapper.selectById(ticketId);
    }

    @Transactional(rollbackFor = Exception.class)
    public ChatCsTicket transferTicket(Long ticketId, Long targetAgentUserId) {
        Long agentUserId = SecurityUtils.getUserId();
        ChatCsTicket ticket = ticketMapper.selectById(ticketId);
        if (ticket == null || !ChatConstants.TICKET_SERVING.equals(ticket.getTicketStatus())) {
            throw new ServiceException("工单状态不允许转接");
        }
        if (!agentUserId.equals(ticket.getAgentId())) {
            throw new ServiceException("仅当前坐席可转接");
        }
        // 移除原坐席成员
        ChatImConversationMember old = getMember(ticket.getConversationId(), agentUserId);
        if (old != null) {
            memberMapper.physicalDeleteById(old.getId());
        }
        bindAgentToTicket(ticket, targetAgentUserId);
        sendSystemMessage(ticket.getConversationId(), agentUserId, "会话已转接");
        return ticketMapper.selectById(ticketId);
    }

    @Transactional(rollbackFor = Exception.class)
    public ChatCsTicket closeTicket(Long ticketId, Integer score) {
        Long userId = SecurityUtils.getUserId();
        ChatCsTicket ticket = ticketMapper.selectById(ticketId);
        if (ticket == null || ChatConstants.TICKET_CLOSED.equals(ticket.getTicketStatus())) {
            throw new ServiceException("工单不存在或已结束");
        }
        if (!userId.equals(ticket.getVisitorId()) && !userId.equals(ticket.getAgentId()) && !SecurityUtils.isAdmin(userId)) {
            throw new ServiceException("无权结束该工单");
        }
        ticket.setTicketStatus(ChatConstants.TICKET_CLOSED);
        ticket.setCloseTime(new Date());
        if (score != null) {
            ticket.setScore(score);
        }
        ticketMapper.updateById(ticket);
        ChatImConversation c = conversationMapper.selectById(ticket.getConversationId());
        if (c != null) {
            c.setStatus(0);
            conversationMapper.updateById(c);
        }
        sendSystemMessage(ticket.getConversationId(), userId, "客服会话已结束");
        return ticket;
    }

    public List<ChatCsTicket> listQueuing(String skillGroup) {
        String group = StringUtils.isEmpty(skillGroup) ? "default" : skillGroup;
        return ticketMapper.selectList(new LambdaQueryWrapper<ChatCsTicket>()
                .eq(ChatCsTicket::getTicketStatus, ChatConstants.TICKET_QUEUING)
                .eq(ChatCsTicket::getSkillGroup, group)
                .orderByAsc(ChatCsTicket::getQueueTime));
    }

    public List<ChatCsTicket> listMyServing() {
        Long userId = SecurityUtils.getUserId();
        return ticketMapper.selectList(new LambdaQueryWrapper<ChatCsTicket>()
                .eq(ChatCsTicket::getAgentId, userId)
                .eq(ChatCsTicket::getTicketStatus, ChatConstants.TICKET_SERVING)
                .orderByDesc(ChatCsTicket::getAcceptTime));
    }

    public List<ChatCsTicket> listMyHistoryTickets() {
        Long userId = SecurityUtils.getUserId();
        return ticketMapper.selectList(new LambdaQueryWrapper<ChatCsTicket>()
                .and(w -> w.eq(ChatCsTicket::getAgentId, userId).or().eq(ChatCsTicket::getVisitorId, userId))
                .eq(ChatCsTicket::getTicketStatus, ChatConstants.TICKET_CLOSED)
                .orderByDesc(ChatCsTicket::getCloseTime)
                .last("limit 50"));
    }

    public Map<String, Object> monitorStats() {
        Map<String, Object> map = new HashMap<>(8);
        Object msgCount = redisService.getCacheObject(ChatConstants.REDIS_METRIC_MSG);
        Object pushFail = redisService.getCacheObject(ChatConstants.REDIS_METRIC_PUSH_FAIL);
        map.put("messageCount", msgCount == null ? 0 : msgCount);
        map.put("pushFailCount", pushFail == null ? 0 : pushFail);
        Long queueLen = redisService.redisTemplate.opsForList().size(ChatConstants.REDIS_CS_QUEUE + "default");
        map.put("csQueueLength", queueLen == null ? 0 : queueLen);
        long serving = ticketMapper.selectCount(new LambdaQueryWrapper<ChatCsTicket>()
                .eq(ChatCsTicket::getTicketStatus, ChatConstants.TICKET_SERVING));
        long queuing = ticketMapper.selectCount(new LambdaQueryWrapper<ChatCsTicket>()
                .eq(ChatCsTicket::getTicketStatus, ChatConstants.TICKET_QUEUING));
        map.put("servingTickets", serving);
        map.put("queuingTickets", queuing);
        return map;
    }

    @Transactional(rollbackFor = Exception.class)
    public Long sendSystemNotifyToUser(Long userId, String content, Map<String, Object> extra) {
        // 系统通知落入「系统」私聊：用 user 0 作为对端
        Long systemId = 0L;
        String peerKey = peerKey(systemId, userId);
        ChatImConversation exist = conversationMapper.selectOne(new LambdaQueryWrapper<ChatImConversation>()
                .eq(ChatImConversation::getPeerKey, peerKey).last("limit 1"));
        if (exist == null) {
            exist = new ChatImConversation();
            exist.setConvType(ChatConstants.TYPE_PRIVATE);
            exist.setPeerKey(peerKey);
            exist.setTitle("系统通知");
            exist.setOwnerId(systemId);
            exist.setStatus(1);
            conversationMapper.insert(exist);
            ensureMember(exist.getId(), userId, ChatConstants.ROLE_MEMBER);
            ensureMember(exist.getId(), systemId, ChatConstants.ROLE_MEMBER);
        }
        SendMessageRequest req = new SendMessageRequest();
        req.setConversationId(exist.getId());
        req.setContentType(ChatConstants.CONTENT_SYSTEM);
        req.setContent(content);
        if (extra != null) {
            req.setExtraJson(JSON.toJSONString(extra));
        }
        return sendInternal(systemId, req).getId();
    }

    // -------------------- helpers --------------------

    private void tryAssignQueued(String skillGroup) {
        String group = StringUtils.isEmpty(skillGroup) ? "default" : skillGroup;
        List<ChatCsAgent> agents = agentMapper.selectList(new LambdaQueryWrapper<ChatCsAgent>()
                .eq(ChatCsAgent::getSkillGroup, group)
                .eq(ChatCsAgent::getAgentStatus, ChatConstants.AGENT_ONLINE));
        if (agents.isEmpty()) {
            return;
        }
        for (ChatCsAgent agent : agents) {
            long serving = ticketMapper.selectCount(new LambdaQueryWrapper<ChatCsTicket>()
                    .eq(ChatCsTicket::getAgentId, agent.getUserId())
                    .eq(ChatCsTicket::getTicketStatus, ChatConstants.TICKET_SERVING));
            int max = agent.getMaxSessions() == null ? 5 : agent.getMaxSessions();
            while (serving < max) {
                Object ticketIdObj = redisService.redisTemplate.opsForList().leftPop(ChatConstants.REDIS_CS_QUEUE + group);
                if (ticketIdObj == null) {
                    break;
                }
                Long ticketId = Long.valueOf(String.valueOf(ticketIdObj));
                ChatCsTicket ticket = ticketMapper.selectById(ticketId);
                if (ticket == null || !ChatConstants.TICKET_QUEUING.equals(ticket.getTicketStatus())) {
                    continue;
                }
                bindAgentToTicket(ticket, agent.getUserId());
                serving++;
            }
        }
    }

    private void bindAgentToTicket(ChatCsTicket ticket, Long agentUserId) {
        ticket.setAgentId(agentUserId);
        ticket.setTicketStatus(ChatConstants.TICKET_SERVING);
        ticket.setAcceptTime(new Date());
        ticketMapper.updateById(ticket);
        ensureMember(ticket.getConversationId(), agentUserId, ChatConstants.ROLE_AGENT);
        sendSystemMessage(ticket.getConversationId(), agentUserId, "客服已接入");
        WsEnvelope env = new WsEnvelope();
        env.setType("SYSTEM");
        env.setConversationId(ticket.getConversationId());
        env.setContent("客服已接入");
        Map<String, Object> data = new HashMap<>(4);
        data.put("ticketId", ticket.getId());
        data.put("agentId", agentUserId);
        env.setData(data);
        pushService.pushEnvelopeToUser(ticket.getVisitorId(), env);
        pushService.pushEnvelopeToUser(agentUserId, env);
    }

    private ChatImMessage sendSystemMessage(Long conversationId, Long senderId, String content) {
        return sendSystemMessage(conversationId, senderId, content, null);
    }

    private ChatImMessage sendSystemMessage(Long conversationId, Long senderId, String content, Map<String, Object> extra) {
        SendMessageRequest req = new SendMessageRequest();
        req.setConversationId(conversationId);
        req.setContentType(ChatConstants.CONTENT_SYSTEM);
        req.setContent(content);
        req.setClientMsgId("sys-" + System.currentTimeMillis() + "-" + senderId);
        if (extra != null && !extra.isEmpty()) {
            req.setExtraJson(JSON.toJSONString(extra));
        }
        return sendInternal(senderId, req);
    }

    private void checkRate(Long userId) {
        String key = ChatConstants.REDIS_RATE + userId;
        Long count = redisService.redisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            redisService.expire(key, 60L, TimeUnit.SECONDS);
        }
        if (count != null && count > chatProperties.getSendRatePerMinute()) {
            throw new ServiceException("发送过于频繁，请稍后再试");
        }
    }

    private void assertGroup(Long conversationId) {
        ChatImConversation c = conversationMapper.selectById(conversationId);
        if (c == null || !ChatConstants.TYPE_GROUP.equals(c.getConvType())) {
            throw new ServiceException("不是群会话");
        }
        if (Objects.equals(c.getStatus(), 0)) {
            throw new ServiceException("群聊已解散");
        }
    }

    private void assertGroupAdmin(Long conversationId) {
        assertGroup(conversationId);
        ChatImConversationMember m = requireMember(conversationId, SecurityUtils.getUserId());
        if (!ChatConstants.ROLE_OWNER.equals(m.getMemberRole()) && !ChatConstants.ROLE_ADMIN.equals(m.getMemberRole())) {
            throw new ServiceException("需要群主或管理员权限");
        }
    }

    private boolean hasPendingJoin(Long conversationId, Long userId) {
        if (conversationId == null || userId == null) {
            return false;
        }
        Long cnt = joinRequestMapper.selectCount(new LambdaQueryWrapper<ChatImGroupJoinRequest>()
                .eq(ChatImGroupJoinRequest::getConversationId, conversationId)
                .eq(ChatImGroupJoinRequest::getUserId, userId)
                .eq(ChatImGroupJoinRequest::getStatus, "pending"));
        return cnt != null && cnt > 0;
    }

    private void createOrRefreshJoinRequest(Long conversationId, Long userId, Long inviterId, String source) {
        ChatImGroupJoinRequest exist = joinRequestMapper.selectOne(new LambdaQueryWrapper<ChatImGroupJoinRequest>()
                .eq(ChatImGroupJoinRequest::getConversationId, conversationId)
                .eq(ChatImGroupJoinRequest::getUserId, userId)
                .eq(ChatImGroupJoinRequest::getStatus, "pending")
                .last("limit 1"));
        if (exist != null) {
            exist.setInviterId(inviterId);
            exist.setSource(source);
            joinRequestMapper.updateById(exist);
            return;
        }
        ChatImGroupJoinRequest req = new ChatImGroupJoinRequest();
        req.setConversationId(conversationId);
        req.setUserId(userId);
        req.setInviterId(inviterId);
        req.setSource(source);
        req.setStatus("pending");
        joinRequestMapper.insert(req);
    }

    private void markJoinApproved(Long conversationId, Long userId) {
        List<ChatImGroupJoinRequest> list = joinRequestMapper.selectList(new LambdaQueryWrapper<ChatImGroupJoinRequest>()
                .eq(ChatImGroupJoinRequest::getConversationId, conversationId)
                .eq(ChatImGroupJoinRequest::getUserId, userId)
                .eq(ChatImGroupJoinRequest::getStatus, "pending"));
        for (ChatImGroupJoinRequest row : list) {
            row.setStatus("approved");
            joinRequestMapper.updateById(row);
        }
    }

    private List<Map<String, Object>> listPendingJoinCards(Long conversationId) {
        List<ChatImGroupJoinRequest> list = joinRequestMapper.selectList(new LambdaQueryWrapper<ChatImGroupJoinRequest>()
                .eq(ChatImGroupJoinRequest::getConversationId, conversationId)
                .eq(ChatImGroupJoinRequest::getStatus, "pending")
                .orderByAsc(ChatImGroupJoinRequest::getGmtCreate));
        List<Map<String, Object>> cards = new ArrayList<>();
        for (ChatImGroupJoinRequest req : list) {
            Map<String, Object> row = new HashMap<>(8);
            row.put("id", String.valueOf(req.getId()));
            row.put("conversationId", String.valueOf(req.getConversationId()));
            row.put("userId", req.getUserId());
            row.put("inviterId", req.getInviterId());
            row.put("source", req.getSource());
            row.put("status", req.getStatus());
            row.put("gmtCreate", req.getGmtCreate());
            SysUser u = findUserById(req.getUserId());
            if (u != null) {
                row.put("userName", u.getUserName());
                row.put("nickName", u.getNickName());
                row.put("avatar", u.getAvatar());
            }
            if (req.getInviterId() != null) {
                row.put("inviterName", displayUserName(req.getInviterId()));
            }
            cards.add(row);
        }
        return cards;
    }

    private void ensureMember(Long conversationId, Long userId, String role) {
        ChatImConversationMember exist = getMember(conversationId, userId);
        if (exist != null) {
            // 再次打开会话时恢复显示
            if (Objects.equals(exist.getHideFlag(), 1)) {
                exist.setHideFlag(0);
                memberMapper.updateById(exist);
            }
            return;
        }
        // 兼容历史软删记录：恢复后可重新入群，避免 uk_conv_user 冲突
        ChatImConversationMember any = memberMapper.selectAnyByConvUser(conversationId, userId);
        if (any != null) {
            memberMapper.restoreById(any.getId(), role, new Date());
            return;
        }
        ChatImConversationMember m = new ChatImConversationMember();
        m.setConversationId(conversationId);
        m.setUserId(userId);
        m.setMemberRole(role);
        m.setLastReadMsgId(0L);
        m.setMute(0);
        m.setTopFlag(0);
        m.setRemindFlag(0);
        m.setHideFlag(0);
        m.setShowMemberNickname(0);
        m.setClearBeforeMsgId(0L);
        m.setJoinTime(new Date());
        memberMapper.insert(m);
    }

    private ChatImConversationMember getMember(Long conversationId, Long userId) {
        return memberMapper.selectOne(new LambdaQueryWrapper<ChatImConversationMember>()
                .eq(ChatImConversationMember::getConversationId, conversationId)
                .eq(ChatImConversationMember::getUserId, userId)
                .last("limit 1"));
    }

    private ChatImConversationMember requireMember(Long conversationId, Long userId) {
        ChatImConversationMember m = getMember(conversationId, userId);
        if (m == null) {
            throw new ServiceException("非会话成员，无权操作");
        }
        return m;
    }

    private String peerKey(Long a, Long b) {
        long min = Math.min(a, b);
        long max = Math.max(a, b);
        return min + "_" + max;
    }

    /** 从 peerKey 或成员表解析对端用户ID */
    private Long resolvePeerUserId(ChatImConversation c, Long selfId) {
        if (c == null || selfId == null) {
            return null;
        }
        if (StringUtils.isNotEmpty(c.getPeerKey()) && c.getPeerKey().contains("_")) {
            String[] parts = c.getPeerKey().split("_");
            if (parts.length == 2) {
                try {
                    Long a = Long.valueOf(parts[0]);
                    Long b = Long.valueOf(parts[1]);
                    if (selfId.equals(a)) {
                        return b;
                    }
                    if (selfId.equals(b)) {
                        return a;
                    }
                }
                catch (NumberFormatException ignored) {
                    // fall through
                }
            }
        }
        List<ChatImConversationMember> members = memberMapper.selectList(new LambdaQueryWrapper<ChatImConversationMember>()
                .eq(ChatImConversationMember::getConversationId, c.getId()));
        for (ChatImConversationMember member : members) {
            if (member.getUserId() != null && !member.getUserId().equals(selfId)) {
                return member.getUserId();
            }
        }
        return null;
    }

    private SysUser findUserById(Long userId) {
        if (userId == null) {
            return null;
        }
        R<List<SysUser>> resp = remoteUserService.searchChatUsers(String.valueOf(userId), SecurityConstants.INNER);
        if (resp == null || resp.getCode() != R.SUCCESS || resp.getData() == null) {
            return null;
        }
        for (SysUser u : resp.getData()) {
            if (u != null && userId.equals(u.getUserId())) {
                return u;
            }
        }
        return resp.getData().isEmpty() ? null : resp.getData().get(0);
    }
}
