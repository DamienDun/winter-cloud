package com.winter.cloud.chat.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 建群请求
 */
@Data
@Schema(description = "建群请求")
public class CreateGroupRequest {

    private String groupName;

    private String announcement;

    /** 成员用户ID列表（兼容旧入参） */
    private List<Long> memberIds;

    /** 成员：用户ID或登录账号，逗号拆分后的单项也可直接传列表 */
    private List<String> members;
}
