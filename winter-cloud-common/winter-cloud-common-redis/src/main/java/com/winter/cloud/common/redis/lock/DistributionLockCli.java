package com.winter.cloud.common.redis.lock;

import lombok.extern.slf4j.Slf4j;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;

import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * 分布式锁（基于 Redisson RLock）
 * <p>
 * 可重入锁 + watchdog 自动续期，避免固定租约到期后锁失效。
 * </p>
 *
 * @author Damien
 */
@Slf4j
public class DistributionLockCli {

    /** 默认等待获取锁的时间（秒） */
    private static final long DEFAULT_WAIT_SECONDS = 1L;

    private final RedissonClient redissonClient;

    public DistributionLockCli(RedissonClient redissonClient) {
        this.redissonClient = redissonClient;
    }

    /**
     * 尝试获取分布式锁（watchdog 自动续期，直到 unlock）
     *
     * @param key 锁唯一标识
     * @return 获取成功返回 key，失败返回 null
     */
    public String lock(String key) throws Exception {
        return lock(key, DEFAULT_WAIT_SECONDS, TimeUnit.SECONDS);
    }

    /**
     * 尝试获取分布式锁
     *
     * @param key      锁唯一标识
     * @param waitTime 最长等待时间
     * @param unit     时间单位
     * @return 获取成功返回 key，失败返回 null
     */
    public String lock(String key, long waitTime, TimeUnit unit) throws Exception {
        RLock lock = redissonClient.getLock(key);
        // 不指定 leaseTime，由 Redisson watchdog 自动续期
        boolean acquired = lock.tryLock(waitTime, unit);
        if (acquired) {
            log.info("获取分布式锁[key={}]", key);
            return key;
        }
        return null;
    }

    /**
     * 加锁并执行业务；仅在成功获取锁后才执行工作单元
     */
    public void lock(String key, Consumer<String> lockUnitOfWorker) {
        String lockId = null;
        try {
            lockId = lock(key);
            if (lockId == null) {
                log.warn("获取分布式锁失败[key={}]", key);
                return;
            }
            if (lockUnitOfWorker != null) {
                lockUnitOfWorker.accept(key);
            }
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        } finally {
            if (lockId != null) {
                unlock(key);
            }
        }
    }

    /**
     * 释放当前线程持有的分布式锁
     */
    public void unlock(String key) {
        RLock lock = redissonClient.getLock(key);
        if (!lock.isHeldByCurrentThread()) {
            return;
        }
        try {
            lock.unlock();
            log.info("释放分布式锁[key={}]", key);
        } catch (Exception ex) {
            log.warn("释放分布式锁异常[key={}]", key, ex);
        }
    }
}
