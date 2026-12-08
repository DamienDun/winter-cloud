package com.winter.cloud.common.export.store;

import com.alibaba.fastjson2.JSON;
import com.winter.cloud.common.export.config.ExportProperties;
import com.winter.cloud.common.export.domain.ExportTaskInfo;
import com.winter.cloud.common.export.domain.ExportTaskStatus;
import com.winter.cloud.common.redis.service.RedisService;
import org.springframework.data.redis.core.RedisTemplate;

import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * 基于 Redis 的导出任务存储
 */
public class RedisExportTaskStore implements ExportTaskStore {

    private static final String KEY_TASK = "export:task:";
    private static final String KEY_USER = "export:user:";

    private final RedisService redisService;
    private final ExportProperties properties;

    public RedisExportTaskStore(RedisService redisService, ExportProperties properties) {
        this.redisService = redisService;
        this.properties = properties;
    }

    @Override
    public void save(ExportTaskInfo task) {
        if (task == null || task.getTaskId() == null) {
            return;
        }
        String key = KEY_TASK + task.getTaskId();
        redisService.setCacheObject(key, task, properties.getTaskTtlSeconds(), TimeUnit.SECONDS);
        if (task.getUserId() != null) {
            bindUserTask(task.getUserId(), task.getTaskId());
        }
    }

    @Override
    public ExportTaskInfo get(String taskId) {
        if (taskId == null) {
            return null;
        }
        Object raw = redisService.getCacheObject(KEY_TASK + taskId);
        if (raw == null) {
            return null;
        }
        if (raw instanceof ExportTaskInfo) {
            return (ExportTaskInfo) raw;
        }
        // Fastjson 可能反序列化为 JSONObject / Map
        return JSON.parseObject(JSON.toJSONString(raw), ExportTaskInfo.class);
    }

    @Override
    @SuppressWarnings("unchecked")
    public long countActiveByUser(Long userId) {
        if (userId == null) {
            return 0L;
        }
        RedisTemplate redisTemplate = redisService.redisTemplate;
        Set<Object> ids = redisTemplate.opsForSet().members(KEY_USER + userId);
        if (ids == null || ids.isEmpty()) {
            return 0L;
        }
        long count = 0L;
        for (Object idObj : ids) {
            ExportTaskInfo task = get(String.valueOf(idObj));
            if (task == null) {
                redisTemplate.opsForSet().remove(KEY_USER + userId, idObj);
                continue;
            }
            if (task.getStatus() == ExportTaskStatus.PENDING || task.getStatus() == ExportTaskStatus.RUNNING) {
                count++;
            } else {
                // 终态任务从用户集合摘掉，避免集合膨胀
                redisTemplate.opsForSet().remove(KEY_USER + userId, idObj);
            }
        }
        return count;
    }

    @Override
    @SuppressWarnings("unchecked")
    public void bindUserTask(Long userId, String taskId) {
        if (userId == null || taskId == null) {
            return;
        }
        String key = KEY_USER + userId;
        RedisTemplate redisTemplate = redisService.redisTemplate;
        redisTemplate.opsForSet().add(key, taskId);
        redisService.expire(key, properties.getTaskTtlSeconds());
    }

    @Override
    @SuppressWarnings("unchecked")
    public void unbindUserTask(Long userId, String taskId) {
        if (userId == null || taskId == null) {
            return;
        }
        redisService.redisTemplate.opsForSet().remove(KEY_USER + userId, taskId);
    }
}
