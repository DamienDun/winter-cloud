package com.winter.cloud.chat.websocket;

import com.alibaba.fastjson2.JSON;
import com.winter.cloud.chat.constant.ChatConstants;
import com.winter.cloud.chat.domain.dto.SendMessageRequest;
import com.winter.cloud.chat.domain.dto.WsEnvelope;
import com.winter.cloud.chat.domain.entity.ChatImMessage;
import com.winter.cloud.chat.service.ChatService;
import com.winter.cloud.chat.service.ChatOnlineService;
import com.winter.cloud.common.core.context.SecurityContextHolder;
import com.winter.cloud.common.core.utils.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

/**
 * IM WebSocket 处理器
 */
@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(ChatWebSocketHandler.class);

    private final ChatSessionRegistry sessionRegistry;
    private final ChatOnlineService onlineService;
    private final ChatService chatService;

    public ChatWebSocketHandler(ChatSessionRegistry sessionRegistry, ChatOnlineService onlineService,
                                ChatService chatService) {
        this.sessionRegistry = sessionRegistry;
        this.onlineService = onlineService;
        this.chatService = chatService;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Long userId = (Long) session.getAttributes().get(ChatConstants.WS_ATTR_USER_ID);
        sessionRegistry.bind(userId, session);
        onlineService.online(userId);
        log.debug("WS 连接建立 userId={}", userId);
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        Long userId = (Long) session.getAttributes().get(ChatConstants.WS_ATTR_USER_ID);
        WsEnvelope req;
        try {
            req = JSON.parseObject(message.getPayload(), WsEnvelope.class);
        } catch (Exception e) {
            sendError(session, "报文格式错误");
            return;
        }
        if (req == null || StringUtils.isEmpty(req.getType())) {
            sendError(session, "缺少 type");
            return;
        }
        String type = req.getType().toUpperCase();
        // WS 线程无 MVC 拦截器，手动写入用户上下文供 SecurityUtils 使用
        SecurityContextHolder.setUserId(String.valueOf(userId));
        Object username = session.getAttributes().get(ChatConstants.WS_ATTR_USERNAME);
        if (username != null) {
            SecurityContextHolder.setUserName(String.valueOf(username));
        }
        try {
            switch (type) {
                case "PING":
                    onlineService.heartbeat(userId);
                    WsEnvelope pong = new WsEnvelope();
                    pong.setType("PONG");
                    session.sendMessage(new TextMessage(JSON.toJSONString(pong)));
                    break;
                case "CHAT":
                    SendMessageRequest sendReq = new SendMessageRequest();
                    sendReq.setConversationId(req.getConversationId());
                    sendReq.setContent(req.getContent());
                    sendReq.setContentType(req.getContentType());
                    sendReq.setClientMsgId(req.getClientMsgId());
                    sendReq.setMentionUserIds(req.getMentionUserIds());
                    sendReq.setMentionAll(req.getMentionAll());
                    sendReq.setExtraJson(req.getExtraJson());
                    ChatImMessage saved = chatService.sendInternal(userId, sendReq);
                    WsEnvelope ack = new WsEnvelope();
                    ack.setType("ACK");
                    ack.setClientMsgId(req.getClientMsgId());
                    ack.setMsgId(saved.getId());
                    ack.setConversationId(saved.getConversationId());
                    ack.setMessage(saved);
                    session.sendMessage(new TextMessage(JSON.toJSONString(ack)));
                    break;
                case "READ":
                    chatService.markRead(req.getConversationId(), req.getLastReadMsgId());
                    break;
                case "TYPING":
                    chatService.typing(req.getConversationId(), userId);
                    break;
                case "RECALL":
                    ChatImMessage recalled = chatService.recall(req.getMsgId());
                    WsEnvelope recallAck = new WsEnvelope();
                    recallAck.setType("ACK");
                    recallAck.setMsgId(recalled.getId());
                    recallAck.setConversationId(recalled.getConversationId());
                    session.sendMessage(new TextMessage(JSON.toJSONString(recallAck)));
                    break;
                default:
                    sendError(session, "未知类型: " + type);
            }
        } catch (Exception e) {
            log.warn("WS 处理失败 userId={} type={}: {}", userId, type, e.getMessage());
            sendError(session, e.getMessage());
        } finally {
            SecurityContextHolder.remove();
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        Long userId = (Long) session.getAttributes().get(ChatConstants.WS_ATTR_USER_ID);
        if (userId != null) {
            sessionRegistry.unbind(userId, session);
            onlineService.offline(userId);
        }
    }

    private void sendError(WebSocketSession session, String msg) {
        try {
            WsEnvelope err = new WsEnvelope();
            err.setType("ERROR");
            err.setError(msg);
            session.sendMessage(new TextMessage(JSON.toJSONString(err)));
        } catch (Exception ignored) {
            // ignore
        }
    }
}
