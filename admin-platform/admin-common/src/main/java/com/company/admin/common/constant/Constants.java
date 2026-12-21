package com.company.admin.common.constant;

/**
 * 全局常量。缓存 Key 统一在此登记，禁止在业务代码里手写字符串。
 */
public interface Constants {

    /** 超级管理员角色标识 */
    String SUPER_ADMIN_ROLE_KEY = "admin";

    /** 超级管理员角色ID（初始化脚本内置，不可删除） */
    Long SUPER_ADMIN_ROLE_ID = 1L;

    /** 超级管理员用户ID */
    Long SUPER_ADMIN_USER_ID = 1L;

    /** 全部权限标识 */
    String ALL_PERMISSION = "*:*:*";

    /** 认证请求头 */
    String TOKEN_HEADER = "Authorization";
    String TOKEN_PREFIX = "Bearer ";

    /** Redis Key 前缀 */
    String LOGIN_TOKEN_PREFIX = "login_token:";
    String REFRESH_TOKEN_PREFIX = "refresh_token:";
    String CAPTCHA_PREFIX = "captcha:";
    String LOGIN_FAIL_PREFIX = "login_fail:";
    String DICT_PREFIX = "sys_dict:";
    String REPEAT_SUBMIT_PREFIX = "repeat_submit:";

    /** 通用状态：0 正常 / 1 停用 */
    int STATUS_NORMAL = 0;
    int STATUS_DISABLE = 1;

    /** 逻辑删除：0 存在 / 2 删除 */
    int DEL_FLAG_NORMAL = 0;
    int DEL_FLAG_DELETED = 2;

    /** 菜单类型 */
    String MENU_TYPE_DIR = "M";
    String MENU_TYPE_MENU = "C";
    String MENU_TYPE_BUTTON = "F";
}
