package com.winter.cloud.chat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 聊天配置
 */
@Component
@ConfigurationProperties(prefix = "winter.chat")
public class ChatProperties {

    /** 撤回时间窗（秒） */
    private long recallWindowSeconds = 120;

    /** 超过该成员数异步扇出 */
    private int asyncFanoutThreshold = 50;

    /** 每分钟发送上限 */
    private int sendRatePerMinute = 120;

    /** 心跳超时（秒） */
    private long heartbeatTimeoutSeconds = 90;

    public long getRecallWindowSeconds() {
        return recallWindowSeconds;
    }

    public void setRecallWindowSeconds(long recallWindowSeconds) {
        this.recallWindowSeconds = recallWindowSeconds;
    }

    public int getAsyncFanoutThreshold() {
        return asyncFanoutThreshold;
    }

    public void setAsyncFanoutThreshold(int asyncFanoutThreshold) {
        this.asyncFanoutThreshold = asyncFanoutThreshold;
    }

    public int getSendRatePerMinute() {
        return sendRatePerMinute;
    }

    public void setSendRatePerMinute(int sendRatePerMinute) {
        this.sendRatePerMinute = sendRatePerMinute;
    }

    public long getHeartbeatTimeoutSeconds() {
        return heartbeatTimeoutSeconds;
    }

    public void setHeartbeatTimeoutSeconds(long heartbeatTimeoutSeconds) {
        this.heartbeatTimeoutSeconds = heartbeatTimeoutSeconds;
    }
}
