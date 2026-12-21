-- =====================================================================
-- V3：补全组织架构（部门）管理的按钮级权限
--
-- 背景：V1 只建了「部门管理」页面级权限（system:dept:list），且当时后端
-- 只有查询接口。本次补齐部门增删改接口后，同步补齐按钮权限，
-- 否则非超管角色拿到页面也点不动任何操作。
--
-- 编号延续 V1/V2 规律：部门管理 menu_id = 5，按钮从 131 起。
-- =====================================================================

INSERT IGNORE INTO sys_menu (menu_id, menu_name, parent_id, order_num, menu_type, visible, status, perms)
VALUES (131, '部门新增', 5, 1, 'F', 0, 0, 'system:dept:add'),
       (132, '部门修改', 5, 2, 'F', 0, 0, 'system:dept:edit'),
       (133, '部门删除', 5, 3, 'F', 0, 0, 'system:dept:remove');

-- 超管角色授予新按钮权限
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
  (1, 131), (1, 132), (1, 133);
