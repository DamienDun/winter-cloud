package com.winter.cloud.chat.domain.dto;

import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * WebSocket 报文信封
 */
@Data
public class WsEnvelope {

    /** CHAT / ACK / PUSH / PING / PONG / TYPING / READ / RECALL / ERROR / SYSTEM */
    private String type;

    private String clientMsgId;

    private Long conversationId;

    private Long msgId;

    private Long lastReadMsgId;

    private String contentType;

    private String content;

    private List<Long> mentionUserIds;

    /** @所有人 */
    private Boolean mentionAll;

    private String extraJson;

    private Object message;

    private String error;

    private Map<String, Object> data;
}
