package com.winter.cloud.chat.service;

import com.alibaba.fastjson2.JSON;
import com.winter.cloud.chat.constant.ChatConstants;
import com.winter.cloud.chat.domain.dto.WsEnvelope;
import com.winter.cloud.chat.domain.entity.ChatImMessage;
import com.winter.cloud.chat.websocket.ChatSessionRegistry;
import com.winter.cloud.common.redis.service.RedisService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * 消息推送：本机 WS + Redis Pub/Sub 跨节点
 */
@Service
public class ChatPushService {

    private static final Logger log = LoggerFactory.getLogger(ChatPushService.class);

    private final ChatSessionRegistry sessionRegistry;
    private final RedisService redisService;
    private final ChatOnlineService onlineService;

    public ChatPushService(ChatSessionRegistry sessionRegistry, RedisService redisService,
                         ChatOnlineService onlineService) {
        this.sessionRegistry = sessionRegistry;
        this.redisService = redisService;
        this.onlineService = onlineService;
    }

    public void pushMessageToUsers(Collection<Long> userIds, ChatImMessage message, Long excludeUserId) {
        WsEnvelope envelope = new WsEnvelope();
        envelope.setType("PUSH");
        envelope.setMessage(message);
        envelope.setConversationId(message.getConversationId());
        envelope.setMsgId(message.getId());
        String payload = JSON.toJSONString(envelope);
        for (Long userId : userIds) {
            if (excludeUserId != null && excludeUserId.equals(userId)) {
                continue;
            }
            deliver(userId, payload);
        }
    }

    public void pushEnvelopeToUser(Long userId, WsEnvelope envelope) {
        deliver(userId, JSON.toJSONString(envelope));
    }

    @SuppressWarnings("unchecked")
    public void deliver(Long userId, String payload) {
        if (sessionRegistry.isLocalOnline(userId)) {
            if (!sendLocal(userId, payload)) {
                incrPushFail();
            }
            return;
        }
        // 注意：RedisTemplate 已用 Fastjson 做 value 序列化，这里传 Map 即可；
        // 若再 JSON.toJSONString 会二次转义，订阅端出现 \" 导致 parse 失败。
        Map<String, Object> event = new HashMap<>(4);
        event.put("userId", userId);
        event.put("payload", payload);
        event.put("fromInstance", onlineService.currentInstanceId());
        redisService.redisTemplate.convertAndSend(ChatConstants.REDIS_PUSH_CHANNEL, event);
    }

    public boolean sendLocal(Long userId, String payload) {
        WebSocketSession session = sessionRegistry.get(userId);
        if (session == null || !session.isOpen()) {
            return false;
        }
        try {
            synchronized (session) {
                session.sendMessage(new TextMessage(payload));
            }
            return true;
        } catch (Exception e) {
            log.warn("WS 推送失败 userId={}: {}", userId, e.getMessage());
            return false;
        }
    }

    private static final long UNREAD_TTL_SECONDS = 30L * 24 * 3600;

    public void incrUnread(Long conversationId, Long userId) {
        String key = ChatConstants.REDIS_UNREAD + conversationId + ":" + userId;
        // 未读计数禁止走 Fastjson ValueSerializer，否则会写成 1L 导致 INCR 失败
        Long v = rawIncr(key);
        if (v != null && v == 1L) {
            redisService.expire(key, UNREAD_TTL_SECONDS);
        }
    }

    public long getUnread(Long conversationId, Long userId) {
        String key = ChatConstants.REDIS_UNREAD + conversationId + ":" + userId;
        return rawGetLong(key);
    }

    public void clearUnread(Long conversationId, Long userId) {
        redisService.deleteObject(ChatConstants.REDIS_UNREAD + conversationId + ":" + userId);
    }

    /** 标为未读：至少置为 1（原始字符串数字，可被后续 INCR） */
    public void markUnread(Long conversationId, Long userId) {
        String key = ChatConstants.REDIS_UNREAD + conversationId + ":" + userId;
        long cur = rawGetLong(key);
        long next = Math.max(cur, 1L);
        rawSetLong(key, next, UNREAD_TTL_SECONDS);
    }

    /** 原始 GET：非纯数字（历史 Fastjson 脏数据）则删掉并视为 0 */
    @SuppressWarnings("unchecked")
    private long rawGetLong(String key) {
        Object raw = redisService.redisTemplate.execute(new RedisCallback<Object>() {
            @Override
            public Object doInRedis(RedisConnection connection) throws DataAccessException {
                byte[] k = keyBytes(key);
                byte[] v = connection.get(k);
                if (v == null || v.length == 0) {
                    return null;
                }
                String s = new String(v, StandardCharsets.UTF_8).trim();
                if (isPlainInteger(s)) {
                    return s;
                }
                // 脏值如 1L / "1" / JSON，直接清理
                connection.del(k);
                return null;
            }
        });
        if (raw == null) {
            return 0L;
        }
        try {
            return Long.parseLong(String.valueOf(raw));
        } catch (Exception e) {
            return 0L;
        }
    }

    @SuppressWarnings("unchecked")
    private void rawSetLong(String key, long value, long ttlSeconds) {
        redisService.redisTemplate.execute(new RedisCallback<Object>() {
            @Override
            public Object doInRedis(RedisConnection connection) throws DataAccessException {
                byte[] k = keyBytes(key);
                byte[] v = String.valueOf(value).getBytes(StandardCharsets.UTF_8);
                connection.setEx(k, ttlSeconds, v);
                return null;
            }
        });
    }

    @SuppressWarnings("unchecked")
    private Long rawIncr(String key) {
        return (Long) redisService.redisTemplate.execute(new RedisCallback<Long>() {
            @Override
            public Long doInRedis(RedisConnection connection) throws DataAccessException {
                byte[] k = keyBytes(key);
                byte[] cur = connection.get(k);
                if (cur != null && cur.length > 0) {
                    String s = new String(cur, StandardCharsets.UTF_8).trim();
                    if (!isPlainInteger(s)) {
                        connection.del(k);
                    }
                }
                Long v = connection.incr(k);
                return v;
            }
        });
    }

    private byte[] keyBytes(String key) {
        // 与 RedisTemplate 的 String key 序列化保持一致
        Object serializer = redisService.redisTemplate.getKeySerializer();
        if (serializer instanceof org.springframework.data.redis.serializer.RedisSerializer) {
            @SuppressWarnings("unchecked")
            byte[] bytes = ((org.springframework.data.redis.serializer.RedisSerializer<Object>) serializer).serialize(key);
            if (bytes != null) {
                return bytes;
            }
        }
        return key.getBytes(StandardCharsets.UTF_8);
    }

    private static boolean isPlainInteger(String s) {
        if (s == null || s.isEmpty()) {
            return false;
        }
        int i = 0;
        if (s.charAt(0) == '-' && s.length() > 1) {
            i = 1;
        }
        for (; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c < '0' || c > '9') {
                return false;
            }
        }
        return true;
    }

    /**
     * 标记「有人@我」：value 存被 @ 的消息ID，便于打开会话后定位。
     */
    public void markAtMe(Long conversationId, Long userId, Long msgId) {
        if (conversationId == null || userId == null) {
            return;
        }
        String key = ChatConstants.REDIS_AT_ME + conversationId + ":" + userId;
        String val = msgId == null ? "1" : String.valueOf(msgId);
        redisService.setCacheObject(key, val, 30L * 24 * 3600, java.util.concurrent.TimeUnit.SECONDS);
    }

    public boolean hasAtMe(Long conversationId, Long userId) {
        Object v = redisService.getCacheObject(ChatConstants.REDIS_AT_ME + conversationId + ":" + userId);
        if (v == null) {
            return false;
        }
        String s = String.valueOf(v);
        return s.length() > 0 && !"0".equals(s) && !"false".equalsIgnoreCase(s);
    }

    /** 最近一次被 @ 的消息ID；无则返回 null */
    public Long getAtMeMsgId(Long conversationId, Long userId) {
        Object v = redisService.getCacheObject(ChatConstants.REDIS_AT_ME + conversationId + ":" + userId);
        if (v == null) {
            return null;
        }
        try {
            long id = Long.parseLong(String.valueOf(v));
            return id > 1 ? id : null;
        } catch (Exception e) {
            return null;
        }
    }

    public void clearAtMe(Long conversationId, Long userId) {
        redisService.deleteObject(ChatConstants.REDIS_AT_ME + conversationId + ":" + userId);
    }

    public void incrMsgMetric() {
        redisService.redisTemplate.opsForValue().increment(ChatConstants.REDIS_METRIC_MSG);
    }

    private void incrPushFail() {
        redisService.redisTemplate.opsForValue().increment(ChatConstants.REDIS_METRIC_PUSH_FAIL);
    }

    @Async
    public void asyncFanout(Collection<Long> userIds, ChatImMessage message, Long excludeUserId) {
        pushMessageToUsers(userIds, message, excludeUserId);
    }
}
