package com.winter.cloud.chat.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 发起私聊：peer 可为用户ID、登录账号；昵称仅唯一命中时可用
 */
@Data
@Schema(description = "发起私聊请求")
public class OpenPrivateRequest {

    /** 对方用户ID / 账号 / 唯一昵称 */
    private String peer;
}