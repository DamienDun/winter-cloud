-- ----------------------------
-- Winter-Cloud 即时通讯（私聊 / 群聊 / 客服）
-- ----------------------------

CREATE TABLE IF NOT EXISTS `chat_im_conversation` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `conv_type` varchar(16) NOT NULL COMMENT '类型：private/group/cs',
  `title` varchar(200) DEFAULT NULL COMMENT '会话标题（群名/客服主题）',
  `peer_key` varchar(64) DEFAULT NULL COMMENT '私聊双方用户ID排序键 min_max',
  `avatar` varchar(500) DEFAULT NULL COMMENT '头像',
  `owner_id` bigint(20) DEFAULT NULL COMMENT '群主/创建人',
  `last_msg_id` bigint(20) DEFAULT NULL COMMENT '最后消息ID',
  `last_msg_content` varchar(500) DEFAULT NULL COMMENT '最后消息摘要',
  `last_msg_time` datetime DEFAULT NULL COMMENT '最后消息时间',
  `status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '1正常 0关闭（客服结束）',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  `gmt_create` datetime DEFAULT NULL,
  `gmt_modified` datetime DEFAULT NULL,
  `gmt_delete` datetime DEFAULT NULL,
  `created_user_id` bigint(20) DEFAULT NULL,
  `modified_user_id` bigint(20) DEFAULT NULL,
  `deleted_user_id` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_peer_key` (`peer_key`),
  KEY `idx_conv_type` (`conv_type`),
  KEY `idx_owner` (`owner_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM会话';

CREATE TABLE IF NOT EXISTS `chat_im_conversation_member` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `conversation_id` bigint(20) NOT NULL COMMENT '会话ID',
  `user_id` bigint(20) NOT NULL COMMENT '用户ID',
  `member_role` varchar(16) NOT NULL DEFAULT 'member' COMMENT 'owner/admin/member/agent/visitor',
  `nickname` varchar(100) DEFAULT NULL COMMENT '群内昵称',
  `last_read_msg_id` bigint(20) DEFAULT 0 COMMENT '已读到的消息ID',
  `mute` tinyint(1) NOT NULL DEFAULT 0 COMMENT '免打扰',
  `fold_flag` tinyint(1) NOT NULL DEFAULT 0 COMMENT '折叠该聊天',
  `follow_member_ids` varchar(2000) DEFAULT NULL COMMENT '关注的群成员userId JSON数组',
  `top_flag` tinyint(1) NOT NULL DEFAULT 0 COMMENT '置顶',
  `remind_flag` tinyint(1) NOT NULL DEFAULT 0 COMMENT '提醒',
  `hide_flag` tinyint(1) NOT NULL DEFAULT 0 COMMENT '不显示该聊天（有新消息时自动恢复）',
  `show_member_nickname` tinyint(1) NOT NULL DEFAULT 0 COMMENT '显示群成员昵称（仅自己）',
  `clear_before_msg_id` bigint(20) DEFAULT 0 COMMENT '对本用户清空历史的水位（仅看其后消息）',
  `join_time` datetime DEFAULT NULL COMMENT '加入时间',
  `remark` varchar(500) DEFAULT NULL COMMENT '会话备注（仅自己可见）',
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0,
  `gmt_create` datetime DEFAULT NULL,
  `gmt_modified` datetime DEFAULT NULL,
  `gmt_delete` datetime DEFAULT NULL,
  `created_user_id` bigint(20) DEFAULT NULL,
  `modified_user_id` bigint(20) DEFAULT NULL,
  `deleted_user_id` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_conv_user` (`conversation_id`,`user_id`),
  KEY `idx_member_user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM会话成员';

CREATE TABLE IF NOT EXISTS `chat_im_message` (
  `id` bigint(20) NOT NULL COMMENT '主键（雪花）',
  `conversation_id` bigint(20) NOT NULL COMMENT '会话ID',
  `sender_id` bigint(20) NOT NULL COMMENT '发送者',
  `content_type` varchar(16) NOT NULL DEFAULT 'text' COMMENT 'text/image/file/system',
  `content` text COMMENT '消息内容',
  `extra_json` varchar(2000) DEFAULT NULL COMMENT '扩展：@用户、文件元数据等',
  `client_msg_id` varchar(64) DEFAULT NULL COMMENT '客户端幂等ID',
  `msg_status` tinyint(1) NOT NULL DEFAULT 1 COMMENT '1正常 2已撤回',
  `remark` varchar(500) DEFAULT NULL,
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0,
  `gmt_create` datetime DEFAULT NULL,
  `gmt_modified` datetime DEFAULT NULL,
  `gmt_delete` datetime DEFAULT NULL,
  `created_user_id` bigint(20) DEFAULT NULL,
  `modified_user_id` bigint(20) DEFAULT NULL,
  `deleted_user_id` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_client_msg` (`conversation_id`,`sender_id`,`client_msg_id`),
  KEY `idx_msg_conv_id` (`conversation_id`,`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM消息';

CREATE TABLE IF NOT EXISTS `chat_im_group` (
  `id` bigint(20) NOT NULL COMMENT '主键，与 chat_im_conversation.id 一致',
  `group_name` varchar(200) NOT NULL COMMENT '群名称',
  `announcement` varchar(1000) DEFAULT NULL COMMENT '群公告',
  `max_members` int NOT NULL DEFAULT 500 COMMENT '人数上限',
  `mute_all` tinyint(1) NOT NULL DEFAULT 0 COMMENT '全员禁言',
  `invite_confirm` tinyint(1) NOT NULL DEFAULT 0 COMMENT '群聊邀请确认',
  `only_admin_rename` tinyint(1) NOT NULL DEFAULT 1 COMMENT '仅群主/管理员可改群名',
  `remark` varchar(500) DEFAULT NULL,
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0,
  `gmt_create` datetime DEFAULT NULL,
  `gmt_modified` datetime DEFAULT NULL,
  `gmt_delete` datetime DEFAULT NULL,
  `created_user_id` bigint(20) DEFAULT NULL,
  `modified_user_id` bigint(20) DEFAULT NULL,
  `deleted_user_id` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='IM群扩展';

-- 群入群申请：开启「群聊邀请确认」后，成员邀请/扫码入群先落待审，由群主或管理员同意后才真正入群
CREATE TABLE IF NOT EXISTS `chat_im_group_join_request` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `conversation_id` bigint(20) NOT NULL COMMENT '群会话ID（对应 chat_im_conversation.id）',
  `user_id` bigint(20) NOT NULL COMMENT '申请人（待入群用户）',
  `inviter_id` bigint(20) DEFAULT NULL COMMENT '邀请人；扫码自助申请可为空或等于申请人',
  `source` varchar(16) NOT NULL DEFAULT 'invite' COMMENT '来源：invite成员邀请 / scan扫群二维码',
  `status` varchar(16) NOT NULL DEFAULT 'pending' COMMENT '状态：pending待审 / approved已同意 / rejected已拒绝',
  `remark` varchar(500) DEFAULT NULL COMMENT '备注',
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除 0否1是',
  `gmt_create` datetime DEFAULT NULL COMMENT '创建时间',
  `gmt_modified` datetime DEFAULT NULL COMMENT '修改时间',
  `gmt_delete` datetime DEFAULT NULL COMMENT '删除时间',
  `created_user_id` bigint(20) DEFAULT NULL COMMENT '创建人',
  `modified_user_id` bigint(20) DEFAULT NULL COMMENT '修改人',
  `deleted_user_id` bigint(20) DEFAULT NULL COMMENT '删除人',
  PRIMARY KEY (`id`),
  KEY `idx_join_conv_status` (`conversation_id`,`status`),
  KEY `idx_join_user` (`conversation_id`,`user_id`,`status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='群入群申请（群聊邀请确认待审）';

CREATE TABLE IF NOT EXISTS `chat_cs_agent` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `user_id` bigint(20) NOT NULL COMMENT '绑定系统用户',
  `agent_name` varchar(100) DEFAULT NULL COMMENT '坐席显示名',
  `skill_group` varchar(100) DEFAULT 'default' COMMENT '技能组',
  `agent_status` varchar(16) NOT NULL DEFAULT 'offline' COMMENT 'online/busy/offline',
  `max_sessions` int NOT NULL DEFAULT 5 COMMENT '最大同时接待数',
  `remark` varchar(500) DEFAULT NULL,
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0,
  `gmt_create` datetime DEFAULT NULL,
  `gmt_modified` datetime DEFAULT NULL,
  `gmt_delete` datetime DEFAULT NULL,
  `created_user_id` bigint(20) DEFAULT NULL,
  `modified_user_id` bigint(20) DEFAULT NULL,
  `deleted_user_id` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_agent_user` (`user_id`),
  KEY `idx_agent_status` (`agent_status`,`skill_group`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客服坐席';

CREATE TABLE IF NOT EXISTS `chat_cs_ticket` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `conversation_id` bigint(20) NOT NULL COMMENT '关联会话',
  `visitor_id` bigint(20) NOT NULL COMMENT '访客用户ID',
  `agent_id` bigint(20) DEFAULT NULL COMMENT '当前坐席用户ID',
  `skill_group` varchar(100) DEFAULT 'default' COMMENT '技能组',
  `ticket_status` varchar(16) NOT NULL DEFAULT 'queuing' COMMENT 'queuing/serving/closed',
  `queue_time` datetime DEFAULT NULL COMMENT '入队时间',
  `accept_time` datetime DEFAULT NULL COMMENT '接起时间',
  `close_time` datetime DEFAULT NULL COMMENT '结束时间',
  `score` tinyint DEFAULT NULL COMMENT '评价分',
  `remark` varchar(500) DEFAULT NULL,
  `is_deleted` tinyint(1) NOT NULL DEFAULT 0,
  `gmt_create` datetime DEFAULT NULL,
  `gmt_modified` datetime DEFAULT NULL,
  `gmt_delete` datetime DEFAULT NULL,
  `created_user_id` bigint(20) DEFAULT NULL,
  `modified_user_id` bigint(20) DEFAULT NULL,
  `deleted_user_id` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_ticket_status` (`ticket_status`),
  KEY `idx_ticket_agent` (`agent_id`),
  KEY `idx_ticket_visitor` (`visitor_id`),
  KEY `idx_ticket_conv` (`conversation_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客服工单';

-- ----------------------------
-- 菜单（2300 段，避开 XXL-JOB 的 2200 段）
-- ----------------------------
INSERT INTO sys_menu VALUES('2300', '即时通讯', '0', '5', 'im', null, '', '', 1, 0, 'M', '0', '0', '', 'message', 'admin', sysdate(), '', null, '即时通讯目录');
INSERT INTO sys_menu VALUES('2301', '我的消息', '2300', '1', 'chat', 'chat/im/index', '', '', 1, 0, 'C', '0', '0', '', 'email', 'admin', sysdate(), '', null, '私聊/群聊（登录即可，无权限码）');
INSERT INTO sys_menu VALUES('2310', '客服工作台', '2300', '2', 'cs', 'chat/cs/desk', '', '', 1, 0, 'C', '0', '0', 'chat:cs:desk', 'peoples', 'admin', sysdate(), '', null, '坐席接待');
INSERT INTO sys_menu VALUES('2311', '坐席状态', '2310', '1', '', '', '', '', 1, 0, 'F', '0', '0', 'chat:cs:status', '#', 'admin', sysdate(), '', null, '');
INSERT INTO sys_menu VALUES('2312', '分配接待', '2310', '2', '', '', '', '', 1, 0, 'F', '0', '0', 'chat:cs:assign', '#', 'admin', sysdate(), '', null, '');
INSERT INTO sys_menu VALUES('2313', '转接结束', '2310', '3', '', '', '', '', 1, 0, 'F', '0', '0', 'chat:cs:transfer', '#', 'admin', sysdate(), '', null, '');
INSERT INTO sys_menu VALUES('2314', '监控查看', '2310', '4', '', '', '', '', 1, 0, 'F', '0', '0', 'chat:monitor:query', '#', 'admin', sysdate(), '', null, '');

INSERT INTO sys_role_menu VALUES ('1', '2300');
INSERT INTO sys_role_menu VALUES ('1', '2301');
INSERT INTO sys_role_menu VALUES ('1', '2310');
INSERT INTO sys_role_menu VALUES ('1', '2311');
INSERT INTO sys_role_menu VALUES ('1', '2312');
INSERT INTO sys_role_menu VALUES ('1', '2313');
INSERT INTO sys_role_menu VALUES ('1', '2314');

-- 已有库增量：私聊设置字段（幂等忽略重复列错误时可手工执行）
-- ALTER TABLE chat_im_conversation_member ADD COLUMN remind_flag tinyint(1) NOT NULL DEFAULT 0 COMMENT '提醒' AFTER top_flag;
-- ALTER TABLE chat_im_conversation_member ADD COLUMN clear_before_msg_id bigint(20) DEFAULT 0 COMMENT '对本用户清空历史的水位' AFTER remind_flag;
-- ALTER TABLE chat_im_conversation_member ADD COLUMN hide_flag tinyint(1) NOT NULL DEFAULT 0 COMMENT '不显示该聊天' AFTER remind_flag;
-- ALTER TABLE chat_im_conversation_member ADD COLUMN show_member_nickname tinyint(1) NOT NULL DEFAULT 0 COMMENT '显示群成员昵称' AFTER hide_flag;
-- ALTER TABLE chat_im_conversation_member MODIFY COLUMN remark varchar(500) DEFAULT NULL COMMENT '会话备注（仅自己可见）';
-- ALTER TABLE chat_im_group ADD COLUMN invite_confirm tinyint(1) NOT NULL DEFAULT 0 COMMENT '群聊邀请确认' AFTER mute_all;
-- ALTER TABLE chat_im_group ADD COLUMN only_admin_rename tinyint(1) NOT NULL DEFAULT 1 COMMENT '仅群主/管理员可改群名' AFTER invite_confirm;
-- ALTER TABLE chat_im_conversation_member ADD COLUMN fold_flag tinyint(1) NOT NULL DEFAULT 0 COMMENT '折叠该聊天' AFTER mute;
-- ALTER TABLE chat_im_conversation_member ADD COLUMN follow_member_ids varchar(2000) DEFAULT NULL COMMENT '关注的群成员userId JSON数组' AFTER fold_flag;
