/**
 * 权限标识常量。
 * <p>必须与后端 sys_menu.perms 完全一致，前端只引用这里的常量，不手写字符串。</p>
 */
export const PERM = {
  USER_LIST: 'system:user:list',
  USER_ADD: 'system:user:add',
  USER_EDIT: 'system:user:edit',
  USER_REMOVE: 'system:user:remove',
  USER_RESET_PWD: 'system:user:resetPwd',

  ROLE_LIST: 'system:role:list',
  ROLE_ADD: 'system:role:add',
  ROLE_EDIT: 'system:role:edit',
  ROLE_REMOVE: 'system:role:remove',
  ROLE_DATA_SCOPE: 'system:role:dataScope',

  MENU_LIST: 'system:menu:list',
  MENU_ADD: 'system:menu:add',
  MENU_EDIT: 'system:menu:edit',
  MENU_REMOVE: 'system:menu:remove',

  DEPT_LIST: 'system:dept:list',
  DEPT_ADD: 'system:dept:add',
  DEPT_EDIT: 'system:dept:edit',
  DEPT_REMOVE: 'system:dept:remove',
} as const;

export type PermKey = (typeof PERM)[keyof typeof PERM];
