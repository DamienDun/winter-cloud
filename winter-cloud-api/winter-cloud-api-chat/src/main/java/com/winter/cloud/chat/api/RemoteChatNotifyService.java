package com.winter.cloud.chat.api;

import com.winter.cloud.chat.api.factory.RemoteChatNotifyFallbackFactory;
import com.winter.cloud.common.core.constant.ServiceNameConstants;
import com.winter.cloud.common.core.web.domain.R;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Map;

/**
 * 其它服务向 IM 投递系统通知消息
 */
@FeignClient(contextId = "remoteChatNotifyService", value = ServiceNameConstants.CHAT_SERVICE,
        fallbackFactory = RemoteChatNotifyFallbackFactory.class)
public interface RemoteChatNotifyService {

    /**
     * 向指定用户私聊会话发送系统消息（无会话则自动创建）
     */
    @PostMapping("/inner/notify/system")
    R<Long> sendSystemNotify(@RequestParam("userId") Long userId,
                             @RequestParam("content") String content,
                             @RequestBody(required = false) Map<String, Object> extra);
}
