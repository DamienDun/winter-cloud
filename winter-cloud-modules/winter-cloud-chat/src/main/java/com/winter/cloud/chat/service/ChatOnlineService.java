package com.winter.cloud.chat.service;

import com.winter.cloud.chat.constant.ChatConstants;
import com.winter.cloud.common.redis.service.RedisService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * 在线路由：userId -> 当前实例 ID
 */
@Service
public class ChatOnlineService {

    private final RedisService redisService;

    @Value("${spring.cloud.client.ip-address:${spring.cloud.client.hostname:unknown}}:${server.port:9206}")
    private String instanceId;

    public ChatOnlineService(RedisService redisService) {
        this.redisService = redisService;
    }

    public String currentInstanceId() {
        return instanceId;
    }

    public void online(Long userId) {
        redisService.setCacheObject(ChatConstants.REDIS_ONLINE + userId, instanceId, 120L, TimeUnit.SECONDS);
    }

    public void heartbeat(Long userId) {
        redisService.expire(ChatConstants.REDIS_ONLINE + userId, 120L, TimeUnit.SECONDS);
    }

    public void offline(Long userId) {
        Object cur = redisService.getCacheObject(ChatConstants.REDIS_ONLINE + userId);
        if (cur != null && instanceId.equals(String.valueOf(cur))) {
            redisService.deleteObject(ChatConstants.REDIS_ONLINE + userId);
        }
    }

    public String locate(Long userId) {
        Object v = redisService.getCacheObject(ChatConstants.REDIS_ONLINE + userId);
        return v == null ? null : String.valueOf(v);
    }
}
