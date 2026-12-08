package com.winter.cloud.chat.domain.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.winter.cloud.common.mybatis.domain.entity.DefaultBaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * IM 群扩展（主键与会话ID一致，手动指定）
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("chat_im_group")
@Schema(description = "IM群扩展")
public class ChatImGroup extends DefaultBaseEntity {

    private static final long serialVersionUID = 1L;

    /** 与 chat_im_conversation.id 保持一致 */
    @TableId(value = "id", type = IdType.INPUT)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    private String groupName;

    private String announcement;

    private Integer maxMembers;

    @Schema(description = "全员禁言")
    private Integer muteAll;

    @Schema(description = "群聊邀请确认 0/1：开启后普通成员邀请/扫码需管理员同意")
    private Integer inviteConfirm;

    @Schema(description = "仅群主/管理员可修改群聊名称 0/1")
    private Integer onlyAdminRename;
}
