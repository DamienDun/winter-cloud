package com.winter.cloud.chat.controller;

import com.winter.cloud.chat.domain.dto.ConversationSettingsRequest;
import com.winter.cloud.chat.domain.dto.CreateGroupRequest;
import com.winter.cloud.chat.domain.dto.GroupInviteRequest;
import com.winter.cloud.chat.domain.dto.GroupUpdateRequest;
import com.winter.cloud.chat.domain.dto.OpenPrivateRequest;
import com.winter.cloud.chat.service.ChatService;
import com.winter.cloud.common.core.web.controller.BaseController;
import com.winter.cloud.common.core.web.domain.AjaxResult;
import com.winter.cloud.common.log.annotation.Log;
import com.winter.cloud.common.log.enums.BusinessType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 会话 / 群管理（我的消息：登录即可，不做菜单权限校验）
 */
@RestController
@RequestMapping("/conversation")
public class ChatConversationController extends BaseController {

    private final ChatService chatService;

    public ChatConversationController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/list")
    public AjaxResult list() {
        return success(chatService.listMyConversations());
    }

    /** 按用户ID或账号找人 */
    @GetMapping("/user/search")
    public AjaxResult searchUser(@RequestParam String keyword) {
        return success(chatService.searchUsers(keyword));
    }

    /** 用户名片（点击头像） */
    @GetMapping("/user/profile/{userId}")
    public AjaxResult userProfile(@PathVariable Long userId) {
        return success(chatService.getUserProfile(userId));
    }

    /** 解析扫码内容（群/用户） */
    @PostMapping("/qr/resolve")
    public AjaxResult resolveQr(@RequestBody Map<String, String> body) {
        String payload = body == null ? null : body.get("payload");
        return success(chatService.resolveQrPayload(payload));
    }

    /** 扫码加入群聊 */
    @PostMapping("/group/{conversationId}/join")
    public AjaxResult joinGroup(@PathVariable Long conversationId) {
        return success(chatService.joinGroupByScan(conversationId));
    }

    /** 发起私聊：支持用户ID或账号 */
    @PostMapping("/private")
    public AjaxResult openPrivate(@RequestBody OpenPrivateRequest req) {
        return success(chatService.openPrivateByPeer(req == null ? null : req.getPeer()));
    }

    /** 兼容旧路径：仅用户ID */
    @PostMapping("/private/{peerUserId}")
    public AjaxResult openPrivateById(@PathVariable Long peerUserId) {
        return success(chatService.openPrivate(peerUserId));
    }

    @Log(title = "创建群聊", businessType = BusinessType.INSERT)
    @PostMapping("/group")
    public AjaxResult createGroup(@RequestBody CreateGroupRequest req) {
        return success(chatService.createGroup(req));
    }

    /** 群详情（含成员名片与权限） */
    @GetMapping("/group/{conversationId}/detail")
    public AjaxResult groupDetail(@PathVariable Long conversationId) {
        return success(chatService.getGroupDetail(conversationId));
    }

    /** 邀请入群：成员均可；支持用户ID/账号；开启邀请确认时可能进入待审 */
    @PostMapping("/group/{conversationId}/invite")
    public AjaxResult invite(@PathVariable Long conversationId, @RequestBody GroupInviteRequest req) {
        return success(chatService.inviteMembers(conversationId,
                req == null ? null : req.getUserIds(),
                req == null ? null : req.getMembers()));
    }

    /** 撤销拉人邀请（邀请人、时限内；可传 userIds 按人撤销） */
    @PostMapping("/group/invite/revoke/{msgId}")
    public AjaxResult revokeInvite(@PathVariable Long msgId, @RequestBody(required = false) Map<String, Object> body) {
        List<Long> userIds = null;
        if (body != null && body.get("userIds") != null) {
            userIds = new ArrayList<>();
            Object raw = body.get("userIds");
            if (raw instanceof List) {
                for (Object o : (List<?>) raw) {
                    if (o == null) {
                        continue;
                    }
                    try {
                        userIds.add(Long.valueOf(String.valueOf(o)));
                    } catch (Exception ignored) {
                        // skip
                    }
                }
            }
        }
        return success(chatService.revokeInvite(msgId, userIds));
    }

    /** 修改群资料 / 群管理开关 */
    @PutMapping("/group/{conversationId}")
    public AjaxResult updateGroup(@PathVariable Long conversationId, @RequestBody GroupUpdateRequest req) {
        return success(chatService.updateGroup(conversationId,
                req == null ? null : req.getGroupName(),
                req == null ? null : req.getAnnouncement(),
                req == null ? null : req.getMuteAll(),
                req == null ? null : req.getInviteConfirm(),
                req == null ? null : req.getOnlyAdminRename()));
    }

    /** 待确认入群申请 */
    @GetMapping("/group/{conversationId}/join-requests")
    public AjaxResult listJoinRequests(@PathVariable Long conversationId) {
        return success(chatService.listPendingJoinRequests(conversationId));
    }

    /** 同意入群申请 */
    @PostMapping("/group/{conversationId}/join-requests/{requestId}/approve")
    public AjaxResult approveJoin(@PathVariable Long conversationId, @PathVariable Long requestId) {
        chatService.approveJoinRequest(conversationId, requestId);
        return success();
    }

    /** 拒绝入群申请 */
    @PostMapping("/group/{conversationId}/join-requests/{requestId}/reject")
    public AjaxResult rejectJoin(@PathVariable Long conversationId, @PathVariable Long requestId) {
        chatService.rejectJoinRequest(conversationId, requestId);
        return success();
    }

    /** 设置成员角色：仅群主；role=admin|member */
    @PutMapping("/group/{conversationId}/member/{userId}/role")
    public AjaxResult setRole(@PathVariable Long conversationId,
                              @PathVariable Long userId,
                              @RequestBody Map<String, String> body) {
        String role = body == null ? null : body.get("role");
        chatService.setMemberRole(conversationId, userId, role);
        return success();
    }

    @DeleteMapping("/group/{conversationId}/member/{userId}")
    public AjaxResult kick(@PathVariable Long conversationId, @PathVariable Long userId) {
        chatService.kickMember(conversationId, userId);
        return success();
    }

    @PostMapping("/group/{conversationId}/quit")
    public AjaxResult quit(@PathVariable Long conversationId) {
        chatService.quitGroup(conversationId);
        return success();
    }

    @PutMapping("/group/{conversationId}/transfer/{newOwnerId}")
    public AjaxResult transfer(@PathVariable Long conversationId, @PathVariable Long newOwnerId) {
        chatService.transferOwner(conversationId, newOwnerId);
        return success();
    }

    /** 解散群：仅群主 */
    @DeleteMapping("/group/{conversationId}")
    public AjaxResult dissolve(@PathVariable Long conversationId) {
        chatService.dissolveGroup(conversationId);
        return success();
    }

    @GetMapping("/{conversationId}/members")
    public AjaxResult members(@PathVariable Long conversationId) {
        return success(chatService.listMemberCards(conversationId));
    }

    /** 会话个人设置：免打扰 / 折叠 / 关注成员 / 置顶 / 提醒 / 不显示 / 备注 */
    @PutMapping("/{conversationId}/settings")
    public AjaxResult updateSettings(@PathVariable Long conversationId,
                                     @RequestBody ConversationSettingsRequest req) {
        return success(chatService.updateMySettings(conversationId,
                req == null ? null : req.getMute(),
                req == null ? null : req.getFoldFlag(),
                req == null ? null : req.getFollowMemberIds(),
                req == null ? null : req.getUpdateFollowMembers(),
                req == null ? null : req.getTopFlag(),
                req == null ? null : req.getRemindFlag(),
                req == null ? null : req.getHideFlag(),
                req == null ? null : req.getUpdateRemark(),
                req == null ? null : req.getRemark(),
                req == null ? null : req.getShowMemberNickname()));
    }

    /** 修改我在本群的昵称 */
    @PutMapping("/group/{conversationId}/my-nickname")
    public AjaxResult updateMyGroupNickname(@PathVariable Long conversationId,
                                            @RequestBody Map<String, String> body) {
        String nickname = body == null ? null : body.get("nickname");
        return success(chatService.updateMyGroupNickname(conversationId, nickname));
    }

    /** 标为未读 */
    @PutMapping("/{conversationId}/unread")
    public AjaxResult markUnread(@PathVariable Long conversationId) {
        chatService.markConversationUnread(conversationId);
        return success();
    }

    /** 删除该聊天（仅自己：清空可见历史 + 不显示） */
    @Log(title = "删除聊天", businessType = BusinessType.DELETE)
    @DeleteMapping("/{conversationId}/chat")
    public AjaxResult deleteChat(@PathVariable Long conversationId) {
        chatService.deleteConversationForMe(conversationId);
        return success();
    }

    /** 清空聊天记录（仅对自己） */
    @Log(title = "清空聊天记录", businessType = BusinessType.DELETE)
    @DeleteMapping("/{conversationId}/messages")
    public AjaxResult clearMessages(@PathVariable Long conversationId) {
        chatService.clearHistory(conversationId);
        return success();
    }
}
