-- Existing DB: admin nickname -> winter; clear avatar for default ice-queen profile
UPDATE sys_user SET nick_name = 'winter', avatar = '' WHERE user_name = 'admin';
UPDATE sys_user SET nick_name = 'winter' WHERE nick_name IN ('Winter', 'RuoYi');
UPDATE sys_user SET nick_name = 'winter' WHERE nick_name = CONVERT(UNHEX('E88BA5E4BE9D') USING utf8mb4);
UPDATE sys_dept SET leader = 'winter' WHERE leader IN ('Winter', 'RuoYi') OR leader = CONVERT(UNHEX('E88BA5E4BE9D') USING utf8mb4);
UPDATE sys_menu SET menu_name = CONVERT(UNHEX('57696E746572E5AE98E7BD91') USING utf8mb4), remark = CONVERT(UNHEX('57696E746572E5AE98E7BD91E59CB0E59D80') USING utf8mb4) WHERE menu_id = 4;
