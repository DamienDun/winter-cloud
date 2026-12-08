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
 * 客服工单
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("chat_cs_ticket")
@Schema(description = "客服工单")
public class ChatCsTicket extends DefaultBaseEntity {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long conversationId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long visitorId;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long agentId;

    private String skillGroup;

    @Schema(description = "queuing/serving/closed")
    private String ticketStatus;

    private Date queueTime;

    private Date acceptTime;

    private Date closeTime;

    private Integer score;
}
