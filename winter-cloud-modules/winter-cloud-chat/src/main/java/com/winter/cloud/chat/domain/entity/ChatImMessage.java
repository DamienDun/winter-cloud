package com.winter.cloud.chat.domain.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import com.winter.cloud.common.mybatis.domain.entity.DefaultBaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * IM 消息
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("chat_im_message")
@Schema(description = "IM消息")
public class ChatImMessage extends DefaultBaseEntity {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long conversationId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long senderId;

    @Schema(description = "text/image/file/system")
    private String contentType;

    private String content;

    @Schema(description = "扩展 JSON：@用户、文件元数据等")
    private String extraJson;

    @Schema(description = "客户端幂等ID")
    private String clientMsgId;

    @Schema(description = "1正常 2已撤回")
    private Integer msgStatus;

    /** 仅我发出的消息：对方是否已读。群聊表示其余成员全部已读 */
    @TableField(exist = false)
    private Boolean peerRead;

    /** 已读这条消息的其他成员数 */
    @TableField(exist = false)
    private Integer readCount;

    /** 其他成员数 */
    @TableField(exist = false)
    private Integer peerCount;

    /** 发送者头像（非库字段，历史/推送填充） */
    @TableField(exist = false)
    private String senderAvatar;

    /** 发送者系统昵称 */
    @TableField(exist = false)
    private String senderNickName;

    /** 发送者登录账号 */
    @TableField(exist = false)
    private String senderUserName;

    /** 发送者本群昵称 */
    @TableField(exist = false)
    private String senderGroupNickname;
}
