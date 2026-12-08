package com.winter.cloud.chat.config;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.winter.cloud.chat.constant.ChatConstants;
import com.winter.cloud.chat.service.ChatPushService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

/**
 * Redis Pub/Sub：跨节点推送
 */
@Configuration
public class ChatRedisPubSubConfig {

    private static final Logger log = LoggerFactory.getLogger(ChatRedisPubSubConfig.class);

    @Bean
    public RedisMessageListenerContainer imPushListenerContainer(RedisConnectionFactory factory,
                                                                 MessageListener imPushMessageListener) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(factory);
        container.addMessageListener(imPushMessageListener, new ChannelTopic(ChatConstants.REDIS_PUSH_CHANNEL));
        return container;
    }

    @Bean
    public MessageListener imPushMessageListener(ChatPushService pushService) {
        return (message, pattern) -> {
            try {
                String body = new String(message.getBody(), java.nio.charset.StandardCharsets.UTF_8);
                // 兼容历史二次序列化：整体是 JSON 字符串 "\"{...}\"" 时先解一层
                body = body.trim();
                if (body.startsWith("\"")) {
                    body = JSON.parseObject(body, String.class);
                }
                int idx = body.indexOf('{');
                if (idx >= 0) {
                    body = body.substring(idx);
                }
                JSONObject obj = JSON.parseObject(body);
                Long userId = obj.getLong("userId");
                String payload = obj.getString("payload");
                if (userId != null && payload != null) {
                    pushService.sendLocal(userId, payload);
                }
            } catch (Exception e) {
                log.warn("处理 IM 推送事件失败: {}", e.getMessage());
            }
        };
    }
}
