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
 * 客服坐席
 */
@Getter
@Setter
@NoArgsConstructor
@TableName("chat_cs_agent")
@Schema(description = "客服坐席")
public class ChatCsAgent extends DefaultBaseEntity {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    private String agentName;

    private String skillGroup;

    @Schema(description = "online/busy/offline")
    private String agentStatus;

    private Integer maxSessions;
}
