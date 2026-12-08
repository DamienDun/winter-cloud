package com.winter.cloud.chat.domain.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.winter.cloud.common.mybatis.domain.entity.DefaultBaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Date;

/**
 * IM 会话成员
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("chat_im_conversation_member")
@Schema(description = "IM会话成员")
public class ChatImConversationMember extends DefaultBaseEntity {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long conversationId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    @Schema(description = "owner/admin/member/agent/visitor")
    private String memberRole;

    private String nickname;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long lastReadMsgId;

    @Schema(description = "免打扰")
    private Integer mute;

    @Schema(description = "折叠该聊天（需免打扰；会话列表归入「折叠的聊天」）")
    private Integer foldFlag;

    @Schema(description = "关注的群成员 userId JSON 数组，免打扰时这些人发言仍强提醒")
    private String followMemberIds;

    @Schema(description = "置顶")
    private Integer topFlag;

    @Schema(description = "提醒")
    private Integer remindFlag;

    @Schema(description = "不显示该聊天（有新消息时自动恢复）")
    private Integer hideFlag;

    @Schema(description = "显示群成员昵称 0/1（仅自己生效）")
    private Integer showMemberNickname;

    @Schema(description = "对本用户清空历史的水位（仅展示其后消息）")
    @JsonSerialize(using = ToStringSerializer.class)
    private Long clearBeforeMsgId;

    private Date joinTime;
}
