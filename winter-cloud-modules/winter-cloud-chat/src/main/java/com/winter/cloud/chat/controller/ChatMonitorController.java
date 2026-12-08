package com.winter.cloud.chat.controller;

import com.winter.cloud.chat.service.ChatService;
import com.winter.cloud.chat.websocket.ChatSessionRegistry;
import com.winter.cloud.common.core.web.controller.BaseController;
import com.winter.cloud.common.core.web.domain.AjaxResult;
import com.winter.cloud.common.security.annotation.RequiresPermissions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * IM 简易监控
 */
@RestController
@RequestMapping("/monitor")
public class ChatMonitorController extends BaseController {

    private final ChatService chatService;
    private final ChatSessionRegistry sessionRegistry;

    public ChatMonitorController(ChatService chatService, ChatSessionRegistry sessionRegistry) {
        this.chatService = chatService;
        this.sessionRegistry = sessionRegistry;
    }

    @RequiresPermissions("chat:monitor:query")
    @GetMapping("/stats")
    public AjaxResult stats() {
        Map<String, Object> map = chatService.monitorStats();
        map.put("localWsConnections", sessionRegistry.localOnlineCount());
        return success(map);
    }
}
