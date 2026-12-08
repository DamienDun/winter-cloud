package com.winter.cloud.chat.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.winter.cloud.common.mybatis.domain.entity.DefaultBaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 群入群申请表 chat_im_group_join_request。
 * <p>
 * 用途：群开启「群聊邀请确认」后，普通成员邀请他人入群或外人扫码入群时，
 * 不直接进群，而是写入本表等待群主/管理员同意或拒绝。
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("chat_im_group_join_request")
@Schema(description = "群入群申请（邀请确认待审）")
public class ChatImGroupJoinRequest extends DefaultBaseEntity {

    private static final long serialVersionUID = 1L;

    /** 群会话ID（与 chat_im_conversation.id / chat_im_group.id 一致） */
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "群会话ID")
    private Long conversationId;

    /** 申请人（待入群用户） */
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "申请人用户ID")
    private Long userId;

    /** 邀请人；扫码自助申请时可为空或等于申请人 */
    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "邀请人用户ID")
    private Long inviterId;

    /** 来源：invite=成员邀请，scan=扫群二维码 */
    @Schema(description = "来源 invite/scan")
    private String source;

    /** 状态：pending=待审，approved=已同意，rejected=已拒绝 */
    @Schema(description = "状态 pending/approved/rejected")
    private String status;
}