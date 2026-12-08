package com.winter.cloud.chat.controller;

import com.winter.cloud.chat.domain.entity.ChatCsAgent;
import com.winter.cloud.chat.domain.entity.ChatCsTicket;
import com.winter.cloud.chat.service.ChatService;
import com.winter.cloud.common.core.web.controller.BaseController;
import com.winter.cloud.common.core.web.domain.AjaxResult;
import com.winter.cloud.common.log.annotation.Log;
import com.winter.cloud.common.log.enums.BusinessType;
import com.winter.cloud.common.security.annotation.RequiresPermissions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 客服工作台
 */
@RestController
@RequestMapping("/cs")
public class ChatCsDeskController extends BaseController {

    private final ChatService chatService;

    public ChatCsDeskController(ChatService chatService) {
        this.chatService = chatService;
    }

    @RequiresPermissions("chat:cs:status")
    @PostMapping("/agent")
    public AjaxResult upsertAgent(@RequestParam(required = false) String agentName,
                                  @RequestParam(required = false) String skillGroup,
                                  @RequestParam(required = false) Integer maxSessions) {
        return success(chatService.upsertMyAgent(agentName, skillGroup, maxSessions));
    }

    @RequiresPermissions("chat:cs:status")
    @PutMapping("/agent/status")
    public AjaxResult status(@RequestParam String status) {
        ChatCsAgent agent = chatService.updateAgentStatus(status);
        return success(agent);
    }

    @RequiresPermissions("chat:im:send")
    @Log(title = "发起客服咨询", businessType = BusinessType.INSERT)
    @PostMapping("/start")
    public AjaxResult start(@RequestParam(required = false) String skillGroup) {
        Map<String, Object> data = chatService.startCs(skillGroup);
        return success(data);
    }

    @RequiresPermissions("chat:cs:desk")
    @GetMapping("/queue")
    public AjaxResult queue(@RequestParam(required = false) String skillGroup) {
        return success(chatService.listQueuing(skillGroup));
    }

    @RequiresPermissions("chat:cs:desk")
    @GetMapping("/serving")
    public AjaxResult serving() {
        return success(chatService.listMyServing());
    }

    @RequiresPermissions("chat:cs:desk")
    @GetMapping("/history")
    public AjaxResult history() {
        return success(chatService.listMyHistoryTickets());
    }

    @RequiresPermissions("chat:cs:assign")
    @Log(title = "接取客服工单", businessType = BusinessType.UPDATE)
    @PostMapping("/accept/{ticketId}")
    public AjaxResult accept(@PathVariable Long ticketId) {
        return success(chatService.acceptTicket(ticketId));
    }

    @RequiresPermissions("chat:cs:transfer")
    @Log(title = "转接客服工单", businessType = BusinessType.UPDATE)
    @PostMapping("/transfer/{ticketId}")
    public AjaxResult transfer(@PathVariable Long ticketId, @RequestParam Long targetAgentUserId) {
        return success(chatService.transferTicket(ticketId, targetAgentUserId));
    }

    @RequiresPermissions("chat:cs:transfer")
    @Log(title = "结束客服工单", businessType = BusinessType.UPDATE)
    @PostMapping("/close/{ticketId}")
    public AjaxResult close(@PathVariable Long ticketId, @RequestParam(required = false) Integer score) {
        ChatCsTicket ticket = chatService.closeTicket(ticketId, score);
        return success(ticket);
    }
}
