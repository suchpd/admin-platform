-- =====================================================================
-- V2：补全菜单管理的按钮级权限
--
-- 背景：V1 只建了「菜单管理」这个页面级权限（system:menu:list），
-- 没有对应的新增/修改/删除按钮权限，导致非超管角色即使拿到菜单管理页面，
-- 也无法执行任何操作。这里按 V1 的编号规律补齐。
-- =====================================================================

INSERT IGNORE INTO sys_menu (menu_id, menu_name, parent_id, order_num, menu_type, visible, status, perms)
VALUES (121, '菜单新增', 4, 1, 'F', 0, 0, 'system:menu:add'),
       (122, '菜单修改', 4, 2, 'F', 0, 0, 'system:menu:edit'),
       (123, '菜单删除', 4, 3, 'F', 0, 0, 'system:menu:remove');

-- 部门管理暂为只读（仅提供部门树查询），这里只补查询权限位，避免菜单点进去空白
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
  (1, 4), (1, 5),
  (1, 121), (1, 122), (1, 123);
