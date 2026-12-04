-- 下线 Quartz 版 winter-job（monitor/job）残留：菜单、角色关联、字典、表
-- 调度统一使用 winter-xxljob；执行后请同步清理 Nacos：
--   1) 删除 dataId=winter-job-dev.yml
--   2) winter-gateway-dev.yml 去掉 id=winter-job / Path=/schedule/** 路由
--   3) sentinel-winter-gateway 去掉 resource=winter-job

DELETE FROM sys_role_menu WHERE menu_id IN (110, 1049, 1050, 1051, 1052, 1053, 1054);
DELETE FROM sys_menu WHERE menu_id IN (110, 1049, 1050, 1051, 1052, 1053, 1054)
   OR parent_id = 110
   OR perms LIKE 'monitor:job%';

DELETE FROM sys_dict_data WHERE dict_type IN ('sys_job_status', 'sys_job_group');
DELETE FROM sys_dict_type WHERE dict_type IN ('sys_job_status', 'sys_job_group');

DROP TABLE IF EXISTS sys_job_log;
DROP TABLE IF EXISTS sys_job;
