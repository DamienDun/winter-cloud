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
 * IM 会话
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("chat_im_conversation")
@Schema(description = "IM会话")
public class ChatImConversation extends DefaultBaseEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "类型：private/group/cs")
    private String convType;

    @Schema(description = "会话标题")
    private String title;

    @Schema(description = "私聊双方用户ID排序键")
    private String peerKey;

    @Schema(description = "头像")
    private String avatar;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "群主/创建人")
    private Long ownerId;

    @JsonSerialize(using = ToStringSerializer.class)
    @Schema(description = "最后消息ID")
    private Long lastMsgId;

    @Schema(description = "最后消息摘要")
    private String lastMsgContent;

    @Schema(description = "最后消息时间")
    private Date lastMsgTime;

    @Schema(description = "1正常 0关闭")
    private Integer status;
}
