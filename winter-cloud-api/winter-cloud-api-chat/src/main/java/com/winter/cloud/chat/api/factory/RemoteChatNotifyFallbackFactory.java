package com.winter.cloud.chat.api.factory;

import com.winter.cloud.chat.api.RemoteChatNotifyService;
import com.winter.cloud.common.core.web.domain.R;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * 聊天通知 Feign 降级
 */
@Component
public class RemoteChatNotifyFallbackFactory implements FallbackFactory<RemoteChatNotifyService> {

    private static final Logger log = LoggerFactory.getLogger(RemoteChatNotifyFallbackFactory.class);

    @Override
    public RemoteChatNotifyService create(Throwable cause) {
        log.error("聊天通知服务调用失败:{}", cause.getMessage());
        return new RemoteChatNotifyService() {
            @Override
            public R<Long> sendSystemNotify(Long userId, String content, Map<String, Object> extra) {
                return R.fail("发送系统通知失败:" + cause.getMessage());
            }
        };
    }
}
