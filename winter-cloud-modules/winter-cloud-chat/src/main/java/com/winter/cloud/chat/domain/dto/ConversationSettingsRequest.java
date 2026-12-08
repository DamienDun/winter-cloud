package com.winter.cloud.chat.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 会话个人设置：免打扰 / 置顶 / 提醒 / 备注 / 不显示
 */
@Getter
@Setter
@Schema(description = "会话个人设置")
public class ConversationSettingsRequest {

    @Schema(description = "免打扰 0/1")
    private Integer mute;

    @Schema(description = "折叠该聊天 0/1（开启时会自动开启免打扰）")
    private Integer foldFlag;

    @Schema(description = "关注的群成员 userId 列表（仅群聊；免打扰下这些人发言仍强提醒）")
    private java.util.List<Long> followMemberIds;

    /** 为 true 时更新关注列表（区分未传与清空） */
    @Schema(description = "是否更新关注的群成员")
    private Boolean updateFollowMembers;

    @Schema(description = "置顶 0/1")
    private Integer topFlag;

    @Schema(description = "提醒 0/1")
    private Integer remindFlag;

    @Schema(description = "不显示该聊天 0/1")
    private Integer hideFlag;

    @Schema(description = "会话备注（仅自己可见）；传空串可清空")
    private String remark;

    /** 为 true 时更新备注字段（区分「未传」与「清空」） */
    @Schema(description = "是否更新备注")
    private Boolean updateRemark;

    @Schema(description = "显示群成员昵称 0/1")
    private Integer showMemberNickname;
}
