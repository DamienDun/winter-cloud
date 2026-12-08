package com.winter.cloud.chat.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 修改群资料 / 群管理开关
 */
@Data
@Schema(description = "修改群资料")
public class GroupUpdateRequest {

    private String groupName;

    private String announcement;

    /** 全员禁言：0/1 */
    private Integer muteAll;

    /** 群聊邀请确认：0/1 */
    private Integer inviteConfirm;

    /** 仅群主/管理员可修改群聊名称：0/1 */
    private Integer onlyAdminRename;
}