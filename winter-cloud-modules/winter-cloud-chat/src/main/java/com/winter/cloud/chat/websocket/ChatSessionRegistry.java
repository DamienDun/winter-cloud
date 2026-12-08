package com.winter.cloud.chat.websocket;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketSession;

import java.io.IOException;
import java.util.Collection;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 本机 WebSocket 会话注册表（userId -> session）
 */
@Component
public class ChatSessionRegistry {

    private final Map<Long, WebSocketSession> sessions = new ConcurrentHashMap<>();

    public void bind(Long userId, WebSocketSession session) {
        WebSocketSession old = sessions.put(userId, session);
        if (old != null && old.isOpen() && old != session) {
            try {
                old.close();
            } catch (IOException ignored) {
                // ignore
            }
        }
    }

    public void unbind(Long userId, WebSocketSession session) {
        sessions.computeIfPresent(userId, (k, v) -> v == session ? null : v);
    }

    public WebSocketSession get(Long userId) {
        return sessions.get(userId);
    }

    public boolean isLocalOnline(Long userId) {
        WebSocketSession s = sessions.get(userId);
        return s != null && s.isOpen();
    }

    public int localOnlineCount() {
        return (int) sessions.values().stream().filter(WebSocketSession::isOpen).count();
    }

    public Collection<WebSocketSession> all() {
        return sessions.values();
    }
}
