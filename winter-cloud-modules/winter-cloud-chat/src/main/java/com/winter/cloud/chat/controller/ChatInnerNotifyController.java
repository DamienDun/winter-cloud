package com.winter.cloud.chat.controller;

import com.winter.cloud.chat.service.ChatService;
import com.winter.cloud.common.core.web.domain.R;
import com.winter.cloud.common.security.annotation.InnerAuth;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 内部系统通知投递
 */
@RestController
@RequestMapping("/inner/notify")
public class ChatInnerNotifyController {

    private final ChatService chatService;

    public ChatInnerNotifyController(ChatService chatService) {
        this.chatService = chatService;
    }

    @InnerAuth
    @PostMapping("/system")
    public R<Long> sendSystemNotify(@RequestParam("userId") Long userId,
                                    @RequestParam("content") String content,
                                    @RequestBody(required = false) Map<String, Object> extra) {
        return R.ok(chatService.sendSystemNotifyToUser(userId, content, extra));
    }
}
