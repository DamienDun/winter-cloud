-- 已有库：数据源管理与 XXL-JOB 同级，侧栏排在 XXL-JOB 下方
-- XXL-JOB(2200) order_num=0；数据源(2100) order_num=1

UPDATE sys_menu
SET parent_id = 0,
    order_num = 1
WHERE menu_id = 2100;
