package com.winter.cloud.chat.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 发送消息请求
 */
@Data
@Schema(description = "发送消息请求")
public class SendMessageRequest {

    private Long conversationId;

    /** text/image/file */
    private String contentType = "text";

    private String content;

    /** 客户端幂等ID */
    private String clientMsgId;

    /** @ 用户列表 */
    private List<Long> mentionUserIds;

    /** @所有人（仅群主/管理员） */
    private Boolean mentionAll;

    /** 扩展 JSON 字符串（文件信息等） */
    private String extraJson;
}
