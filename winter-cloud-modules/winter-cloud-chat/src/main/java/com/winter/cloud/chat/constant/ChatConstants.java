package com.winter.cloud.chat.constant;

/**
 * IM 常量
 */
public final class ChatConstants {
    private ChatConstants() {
    }

    public static final String TYPE_PRIVATE = "private";
    public static final String TYPE_GROUP = "group";
    public static final String TYPE_CS = "cs";

    public static final String CONTENT_TEXT = "text";
    public static final String CONTENT_IMAGE = "image";
    public static final String CONTENT_FILE = "file";
    public static final String CONTENT_CARD = "card";
    /** 合并转发的聊天记录 */
    public static final String CONTENT_MERGE = "merge";
    public static final String CONTENT_SYSTEM = "system";

    public static final String ROLE_OWNER = "owner";
    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_MEMBER = "member";
    public static final String ROLE_AGENT = "agent";
    public static final String ROLE_VISITOR = "visitor";

    public static final String AGENT_ONLINE = "online";
    public static final String AGENT_BUSY = "busy";
    public static final String AGENT_OFFLINE = "offline";

    public static final String TICKET_QUEUING = "queuing";
    public static final String TICKET_SERVING = "serving";
    public static final String TICKET_CLOSED = "closed";

    public static final int MSG_NORMAL = 1;
    public static final int MSG_RECALLED = 2;

    /** Redis：在线路由 userId -> instanceId */
    public static final String REDIS_ONLINE = "im:online:";
    /** Redis：未读 conversation:user */
    public static final String REDIS_UNREAD = "im:unread:";
    /** Redis：被 @ 未读提示 conversation:user（进入会话后清除） */
    public static final String REDIS_AT_ME = "im:atme:";
    /** Redis Pub/Sub 频道 */
    public static final String REDIS_PUSH_CHANNEL = "im:push";
    /** Redis 客服排队 list skillGroup */
    public static final String REDIS_CS_QUEUE = "im:cs:queue:";
    /** Redis 发消息限流 */
    public static final String REDIS_RATE = "im:rate:";
    /** Redis 监控计数 */
    public static final String REDIS_METRIC_MSG = "im:metric:msg:count";
    public static final String REDIS_METRIC_PUSH_FAIL = "im:metric:push:fail";

    public static final String WS_ATTR_USER_ID = "userId";
    public static final String WS_ATTR_USERNAME = "username";
}
