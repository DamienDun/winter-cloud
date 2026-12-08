package com.winter.cloud.chat.mapper;

import com.winter.cloud.chat.domain.entity.ChatImConversationMember;
import com.winter.cloud.common.mybatis.mapper.DefaultBaseMapper;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Date;

/**
 * 会话成员 Mapper
 */
public interface ChatConversationMemberMapper extends DefaultBaseMapper<ChatImConversationMember> {

    /** 含逻辑删除记录，用于重新拉人时恢复 */
    @Select("SELECT * FROM chat_im_conversation_member WHERE conversation_id = #{conversationId} AND user_id = #{userId} LIMIT 1")
    ChatImConversationMember selectAnyByConvUser(@Param("conversationId") Long conversationId,
                                                 @Param("userId") Long userId);

    /** 物理删除，避免 uk_conv_user 与软删记录冲突 */
    @Delete("DELETE FROM chat_im_conversation_member WHERE id = #{id}")
    int physicalDeleteById(@Param("id") Long id);

    /** 恢复已软删成员 */
    @Update("UPDATE chat_im_conversation_member SET is_deleted = 0, gmt_delete = NULL, deleted_user_id = NULL, "
            + "member_role = #{role}, join_time = #{joinTime}, hide_flag = 0, last_read_msg_id = 0, "
            + "gmt_modified = NOW() WHERE id = #{id}")
    int restoreById(@Param("id") Long id, @Param("role") String role, @Param("joinTime") Date joinTime);
}
