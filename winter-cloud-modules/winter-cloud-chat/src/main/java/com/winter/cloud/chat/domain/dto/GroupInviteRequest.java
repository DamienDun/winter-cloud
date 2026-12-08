package com.winter.cloud.chat.domain.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * ������Ⱥ��֧���û�ID���˺�
 */
@Data
@Schema(description = "������Ⱥ����")
public class GroupInviteRequest {

    /** �û�ID���˺��б� */
    private List<String> members;

    /** ���ݾ���� */
    private List<Long> userIds;
}
