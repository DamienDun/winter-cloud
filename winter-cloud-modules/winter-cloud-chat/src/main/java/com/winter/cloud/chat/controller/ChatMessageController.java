package com.winter.cloud.chat.controller;

import com.winter.cloud.chat.domain.dto.SendMessageRequest;
import com.winter.cloud.chat.service.ChatService;
import com.winter.cloud.common.core.web.controller.BaseController;
import com.winter.cloud.common.core.web.domain.AjaxResult;
import com.winter.cloud.common.log.annotation.Log;
import com.winter.cloud.common.log.enums.BusinessType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消息收发 / 历史 / 已读 / 撤回（我的消息：登录即可）
 */
@RestController
@RequestMapping("/message")
public class ChatMessageController extends BaseController {

    private final ChatService chatService;

    public ChatMessageController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping("/history")
    public AjaxResult history(@RequestParam Long conversationId,
                              @RequestParam(required = false) Long beforeMsgId,
                              @RequestParam(required = false) Integer limit) {
        return success(chatService.history(conversationId, beforeMsgId, limit));
    }

    /** 查找聊天内容：keyword 必填；conversationId 可选（限定当前会话） */
    @GetMapping("/search")
    public AjaxResult search(@RequestParam String keyword,
                             @RequestParam(required = false) Long conversationId,
                             @RequestParam(required = false) Integer limit) {
        return success(chatService.searchMessages(keyword, conversationId, limit));
    }

    @Log(title = "发送IM消息", businessType = BusinessType.INSERT)
    @PostMapping("/send")
    public AjaxResult send(@RequestBody SendMessageRequest req) {
        return success(chatService.send(req));
    }

    @PutMapping("/read")
    public AjaxResult read(@RequestParam Long conversationId,
                           @RequestParam(required = false) Long lastReadMsgId) {
        chatService.markRead(conversationId, lastReadMsgId);
        return success();
    }

    @Log(title = "撤回IM消息", businessType = BusinessType.UPDATE)
    @PostMapping("/recall/{msgId}")
    public AjaxResult recall(@PathVariable Long msgId) {
        return success(chatService.recall(msgId));
    }
}
