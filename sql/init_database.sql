-- =====================================================================
-- 企业内部管理系统 · 数据库初始化脚本（独立执行版）
-- 适用：MySQL 8.0+
-- 用法：mysql -uroot -p < init_database.sql
--      或在 Navicat / DataGrip 中整段执行
-- 说明：脚本幂等，可重复执行（IF NOT EXISTS + INSERT IGNORE）
--      工程内由 Flyway 管理的版本是 db/migration/V1__init_schema.sql，
--      两者结构一致，改动时需同步
-- =====================================================================

-- 1. 创建数据库
CREATE DATABASE IF NOT EXISTS `admin_platform`
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_general_ci;

USE `admin_platform`;

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 2. 组织架构
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_dept (
  dept_id     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '部门ID',
  parent_id   BIGINT       NOT NULL DEFAULT 0      COMMENT '父部门ID，根为0',
  ancestors   VARCHAR(500) NOT NULL DEFAULT ''     COMMENT '祖级列表，逗号分隔，如 0,100,101',
  dept_name   VARCHAR(50)  NOT NULL                COMMENT '部门名称',
  dept_code   VARCHAR(64)  DEFAULT NULL            COMMENT '部门编码',
  order_num   INT          NOT NULL DEFAULT 0      COMMENT '显示顺序',
  leader      VARCHAR(30)  DEFAULT NULL            COMMENT '负责人',
  phone       VARCHAR(20)  DEFAULT NULL            COMMENT '联系电话',
  email       VARCHAR(64)  DEFAULT NULL            COMMENT '邮箱',
  status      TINYINT      NOT NULL DEFAULT 0      COMMENT '状态：0正常 1停用',
  del_flag    TINYINT      NOT NULL DEFAULT 0      COMMENT '删除标志：0存在 2删除',
  create_by   VARCHAR(64)  DEFAULT NULL,
  create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by   VARCHAR(64)  DEFAULT NULL,
  update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (dept_id),
  KEY idx_parent_id (parent_id),
  KEY idx_ancestors (ancestors(100))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='部门表';

CREATE TABLE IF NOT EXISTS sys_post (
  post_id     BIGINT      NOT NULL AUTO_INCREMENT COMMENT '岗位ID',
  post_code   VARCHAR(64) NOT NULL                COMMENT '岗位编码',
  post_name   VARCHAR(50) NOT NULL                COMMENT '岗位名称',
  post_sort   INT         NOT NULL DEFAULT 0      COMMENT '显示顺序',
  status      TINYINT     NOT NULL DEFAULT 0,
  create_time DATETIME    DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (post_id),
  UNIQUE KEY uk_post_code (post_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='岗位表';

-- ---------------------------------------------------------------------
-- 3. 用户与角色
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_user (
  user_id         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '用户ID',
  dept_id         BIGINT       DEFAULT NULL            COMMENT '所属部门ID',
  username        VARCHAR(30)  NOT NULL                COMMENT '登录账号',
  nickname        VARCHAR(30)  NOT NULL                COMMENT '姓名/昵称',
  email           VARCHAR(64)  DEFAULT NULL,
  phone           VARCHAR(20)  DEFAULT NULL,
  sex             TINYINT      DEFAULT 2               COMMENT '性别：0男 1女 2未知',
  avatar          VARCHAR(255) DEFAULT NULL            COMMENT '头像地址',
  password        VARCHAR(100) DEFAULT NULL            COMMENT 'BCrypt 密文',
  status          TINYINT      NOT NULL DEFAULT 0      COMMENT '状态：0正常 1停用',
  login_ip        VARCHAR(128) DEFAULT NULL            COMMENT '最后登录IP',
  login_date      DATETIME     DEFAULT NULL            COMMENT '最后登录时间',
  pwd_update_time DATETIME     DEFAULT NULL            COMMENT '密码最后修改时间',
  remark          VARCHAR(500) DEFAULT NULL,
  del_flag        TINYINT      NOT NULL DEFAULT 0,
  create_by       VARCHAR(64)  DEFAULT NULL,
  create_time     DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64)  DEFAULT NULL,
  update_time     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (user_id),
  UNIQUE KEY uk_username (username),
  KEY idx_dept_id (dept_id),
  KEY idx_phone (phone)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE IF NOT EXISTS sys_role (
  role_id     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '角色ID',
  role_name   VARCHAR(30)  NOT NULL                COMMENT '角色名称',
  role_key    VARCHAR(100) NOT NULL                COMMENT '角色权限字符串',
  role_sort   INT          NOT NULL DEFAULT 0      COMMENT '显示顺序',
  data_scope  TINYINT      NOT NULL DEFAULT 5      COMMENT '数据范围：1全部 2自定义 3本部门 4本部门及以下 5仅本人',
  status      TINYINT      NOT NULL DEFAULT 0,
  del_flag    TINYINT      NOT NULL DEFAULT 0,
  remark      VARCHAR(500) DEFAULT NULL,
  create_by   VARCHAR(64)  DEFAULT NULL,
  create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by   VARCHAR(64)  DEFAULT NULL,
  update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (role_id),
  UNIQUE KEY uk_role_key (role_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

CREATE TABLE IF NOT EXISTS sys_user_role (
  user_id BIGINT NOT NULL COMMENT '用户ID',
  role_id BIGINT NOT NULL COMMENT '角色ID',
  PRIMARY KEY (user_id, role_id),
  KEY idx_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户角色关联表';

CREATE TABLE IF NOT EXISTS sys_user_post (
  user_id BIGINT NOT NULL,
  post_id BIGINT NOT NULL,
  PRIMARY KEY (user_id, post_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户岗位关联表';

CREATE TABLE IF NOT EXISTS sys_role_dept (
  role_id BIGINT NOT NULL COMMENT '角色ID',
  dept_id BIGINT NOT NULL COMMENT '部门ID（自定义数据范围）',
  PRIMARY KEY (role_id, dept_id),
  KEY idx_dept_id (dept_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色部门关联表（数据权限）';

-- ---------------------------------------------------------------------
-- 4. 菜单与功能权限
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_menu (
  menu_id     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '菜单ID',
  menu_name   VARCHAR(50)  NOT NULL                COMMENT '菜单名称',
  parent_id   BIGINT       NOT NULL DEFAULT 0      COMMENT '父菜单ID，根为0',
  order_num   INT          NOT NULL DEFAULT 0      COMMENT '显示顺序',
  path        VARCHAR(200) DEFAULT NULL            COMMENT '路由地址',
  component   VARCHAR(255) DEFAULT NULL            COMMENT '前端组件路径',
  menu_type   CHAR(1)      NOT NULL                COMMENT '类型：M目录 C菜单 F按钮',
  visible     TINYINT      DEFAULT 0               COMMENT '显示状态：0显示 1隐藏',
  status      TINYINT      DEFAULT 0               COMMENT '状态：0正常 1停用',
  perms       VARCHAR(100) DEFAULT NULL            COMMENT '权限标识，如 system:user:add',
  icon        VARCHAR(100) DEFAULT '#'             COMMENT '图标',
  create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (menu_id),
  KEY idx_parent_id (parent_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='菜单与功能权限表';

CREATE TABLE IF NOT EXISTS sys_role_menu (
  role_id BIGINT NOT NULL COMMENT '角色ID',
  menu_id BIGINT NOT NULL COMMENT '菜单ID',
  PRIMARY KEY (role_id, menu_id),
  KEY idx_menu_id (menu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色菜单关联表';

-- ---------------------------------------------------------------------
-- 5. 字典、参数、日志
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_dict_type (
  dict_id     BIGINT       NOT NULL AUTO_INCREMENT,
  dict_name   VARCHAR(100) NOT NULL COMMENT '字典名称',
  dict_type   VARCHAR(100) NOT NULL COMMENT '字典类型，如 sys_user_sex',
  status      TINYINT      NOT NULL DEFAULT 0,
  remark      VARCHAR(500) DEFAULT NULL,
  create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (dict_id),
  UNIQUE KEY uk_dict_type (dict_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典类型表';

CREATE TABLE IF NOT EXISTS sys_dict_data (
  dict_code  BIGINT       NOT NULL AUTO_INCREMENT,
  dict_sort  INT          NOT NULL DEFAULT 0,
  dict_label VARCHAR(100) NOT NULL COMMENT '字典标签',
  dict_value VARCHAR(100) NOT NULL COMMENT '字典键值',
  dict_type  VARCHAR(100) NOT NULL COMMENT '字典类型',
  is_default CHAR(1)      DEFAULT 'N',
  status     TINYINT      NOT NULL DEFAULT 0,
  create_time DATETIME    DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (dict_code),
  KEY idx_dict_type (dict_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典数据表';

CREATE TABLE IF NOT EXISTS sys_config (
  config_id    BIGINT       NOT NULL AUTO_INCREMENT,
  config_name  VARCHAR(100) NOT NULL COMMENT '参数名称',
  config_key   VARCHAR(100) NOT NULL COMMENT '参数键名',
  config_value VARCHAR(500) NOT NULL COMMENT '参数键值',
  config_type  CHAR(1)      DEFAULT 'N' COMMENT '是否内置：Y是 N否',
  remark       VARCHAR(500) DEFAULT NULL,
  create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (config_id),
  UNIQUE KEY uk_config_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='参数配置表';

CREATE TABLE IF NOT EXISTS sys_oper_log (
  oper_id        BIGINT       NOT NULL AUTO_INCREMENT,
  title          VARCHAR(50)  DEFAULT NULL COMMENT '模块标题',
  business_type  TINYINT      DEFAULT 0    COMMENT '业务类型',
  method         VARCHAR(200) DEFAULT NULL,
  request_method VARCHAR(10)  DEFAULT NULL,
  oper_name      VARCHAR(50)  DEFAULT NULL COMMENT '操作人',
  dept_name      VARCHAR(50)  DEFAULT NULL,
  oper_url       VARCHAR(255) DEFAULT NULL,
  oper_ip        VARCHAR(128) DEFAULT NULL,
  oper_param     VARCHAR(2000) DEFAULT NULL COMMENT '请求参数（已脱敏）',
  json_result    VARCHAR(2000) DEFAULT NULL,
  status         TINYINT      DEFAULT 0    COMMENT '0正常 1异常',
  error_msg      VARCHAR(2000) DEFAULT NULL,
  cost_time      BIGINT       DEFAULT 0    COMMENT '耗时毫秒',
  oper_time      DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (oper_id),
  KEY idx_oper_time (oper_time),
  KEY idx_oper_name (oper_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='操作日志表';

CREATE TABLE IF NOT EXISTS sys_login_log (
  info_id        BIGINT       NOT NULL AUTO_INCREMENT,
  username       VARCHAR(50)  DEFAULT NULL,
  ipaddr         VARCHAR(128) DEFAULT NULL,
  login_location VARCHAR(255) DEFAULT NULL,
  browser        VARCHAR(50)  DEFAULT NULL,
  os             VARCHAR(50)  DEFAULT NULL,
  status         CHAR(1)      DEFAULT '0' COMMENT '0成功 1失败',
  msg            VARCHAR(255) DEFAULT NULL,
  login_time     DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (info_id),
  KEY idx_login_time (login_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='登录日志表';

-- ---------------------------------------------------------------------
-- 6. 微信与消息中心（未认证阶段表结构先建好）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS sys_wechat_config (
  config_id     BIGINT       NOT NULL AUTO_INCREMENT,
  app_id        VARCHAR(64)  NOT NULL COMMENT '公众号 AppID',
  app_secret    VARCHAR(128) NOT NULL COMMENT 'AppSecret（加密存储）',
  token         VARCHAR(64)  NOT NULL COMMENT '服务器配置 Token',
  aes_key       VARCHAR(64)  DEFAULT NULL COMMENT '消息加解密密钥',
  original_id   VARCHAR(64)  DEFAULT NULL COMMENT '公众号原始ID',
  account_type  TINYINT      NOT NULL DEFAULT 1 COMMENT '类型：1服务号 2订阅号',
  verify_status TINYINT      NOT NULL DEFAULT 0 COMMENT '认证状态：0未认证 1已认证',
  enabled       TINYINT      NOT NULL DEFAULT 0 COMMENT '是否启用',
  create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_time   DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (config_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='公众号配置表';

CREATE TABLE IF NOT EXISTS sys_message_template (
  template_id    BIGINT       NOT NULL AUTO_INCREMENT,
  template_code  VARCHAR(64)  NOT NULL COMMENT '业务模板编码',
  template_name  VARCHAR(100) NOT NULL COMMENT '模板名称',
  channel        VARCHAR(20)  NOT NULL COMMENT '渠道：WECHAT/INAPP/MAIL/SMS',
  wx_template_id VARCHAR(128) DEFAULT NULL COMMENT '微信侧模板ID',
  title_tpl      VARCHAR(255) DEFAULT NULL COMMENT '标题模板',
  content_tpl    TEXT         COMMENT '内容模板，支持 ${var} 占位',
  field_mapping  VARCHAR(1000) DEFAULT NULL COMMENT '字段映射 JSON',
  status         TINYINT      NOT NULL DEFAULT 0,
  create_time    DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (template_id),
  UNIQUE KEY uk_code_channel (template_code, channel)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息模板表';

CREATE TABLE IF NOT EXISTS sys_user_wechat (
  id        BIGINT      NOT NULL AUTO_INCREMENT,
  user_id   BIGINT      NOT NULL COMMENT '系统用户ID',
  openid    VARCHAR(64) NOT NULL COMMENT '公众号 openid',
  unionid   VARCHAR(64) DEFAULT NULL COMMENT '开放平台 unionid',
  nickname  VARCHAR(64) DEFAULT NULL,
  subscribe TINYINT     NOT NULL DEFAULT 0 COMMENT '是否关注：0否 1是',
  bind_time DATETIME    DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uk_user_id (user_id),
  UNIQUE KEY uk_openid (openid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户微信绑定表';

CREATE TABLE IF NOT EXISTS sys_message_record (
  record_id     BIGINT       NOT NULL AUTO_INCREMENT,
  user_id       BIGINT       NOT NULL,
  template_code VARCHAR(64)  NOT NULL,
  channel       VARCHAR(20)  NOT NULL,
  title         VARCHAR(255) DEFAULT NULL,
  content       TEXT,
  send_status   TINYINT      NOT NULL DEFAULT 0 COMMENT '0待发送 1成功 2失败',
  retry_count   INT          DEFAULT 0,
  error_msg     VARCHAR(500) DEFAULT NULL,
  biz_type      VARCHAR(50)  DEFAULT NULL,
  biz_id        VARCHAR(64)  DEFAULT NULL,
  read_flag     TINYINT      DEFAULT 0 COMMENT '站内信已读标记',
  create_time   DATETIME     DEFAULT CURRENT_TIMESTAMP,
  send_time     DATETIME     DEFAULT NULL,
  PRIMARY KEY (record_id),
  KEY idx_user_status (user_id, send_status),
  KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='消息发送记录表';

-- ---------------------------------------------------------------------
-- 7. 初始化数据
-- ---------------------------------------------------------------------

-- 根部门
INSERT IGNORE INTO sys_dept (dept_id, parent_id, ancestors, dept_name, order_num, status, create_by)
VALUES (100, 0, '0', '总公司', 0, 0, 'system');

-- 超级管理员账号：admin / admin123
-- 密文为 BCrypt(admin123)，首次登录后请立即修改密码
INSERT IGNORE INTO sys_user (user_id, dept_id, username, nickname, password, status, pwd_update_time, create_by)
VALUES (1, 100, 'admin', '系统管理员',
        '$2a$10$7JB720yubVSZvUI0rEqK/.VqGOZTH.ulu33dHOiBE8ByOhJIrdAu2',
        0, NOW(), 'system');

-- 超级管理员角色：全部数据
INSERT IGNORE INTO sys_role (role_id, role_name, role_key, role_sort, data_scope, status, remark, create_by)
VALUES (1, '超级管理员', 'admin', 0, 1, 0, '拥有全部权限与全部数据范围', 'system');

INSERT IGNORE INTO sys_user_role (user_id, role_id) VALUES (1, 1);

-- 菜单：系统管理
INSERT IGNORE INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon)
VALUES (1, '系统管理', 0, 1, '/system', 'Layout', 'M', 0, 0, NULL, 'SettingOutlined');

INSERT IGNORE INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, menu_type, visible, status, perms, icon)
VALUES (2, '用户管理', 1, 1, '/system/user', 'system/user/index', 'C', 0, 0, 'system:user:list', 'UserOutlined'),
       (3, '角色管理', 1, 2, '/system/role', 'system/role/index', 'C', 0, 0, 'system:role:list', 'TeamOutlined'),
       (4, '菜单管理', 1, 3, '/system/menu', 'system/menu/index', 'C', 0, 0, 'system:menu:list', 'MenuOutlined'),
       (5, '部门管理', 1, 4, '/system/dept', 'system/dept/index', 'C', 0, 0, 'system:dept:list', 'ApartmentOutlined');

-- 按钮权限：用户
INSERT IGNORE INTO sys_menu (menu_id, menu_name, parent_id, order_num, menu_type, visible, status, perms)
VALUES (101, '用户新增', 2, 1, 'F', 0, 0, 'system:user:add'),
       (102, '用户修改', 2, 2, 'F', 0, 0, 'system:user:edit'),
       (103, '用户删除', 2, 3, 'F', 0, 0, 'system:user:remove'),
       (104, '重置密码', 2, 4, 'F', 0, 0, 'system:user:resetPwd');

-- 按钮权限：角色
INSERT IGNORE INTO sys_menu (menu_id, menu_name, parent_id, order_num, menu_type, visible, status, perms)
VALUES (111, '角色新增', 3, 1, 'F', 0, 0, 'system:role:add'),
       (112, '角色修改', 3, 2, 'F', 0, 0, 'system:role:edit'),
       (113, '角色删除', 3, 3, 'F', 0, 0, 'system:role:remove'),
       (114, '数据权限', 3, 4, 'F', 0, 0, 'system:role:dataScope');

-- 按钮权限：菜单
INSERT IGNORE INTO sys_menu (menu_id, menu_name, parent_id, order_num, menu_type, visible, status, perms)
VALUES (121, '菜单新增', 4, 1, 'F', 0, 0, 'system:menu:add'),
       (122, '菜单修改', 4, 2, 'F', 0, 0, 'system:menu:edit'),
       (123, '菜单删除', 4, 3, 'F', 0, 0, 'system:menu:remove');

-- 按钮权限：部门（组织架构）
INSERT IGNORE INTO sys_menu (menu_id, menu_name, parent_id, order_num, menu_type, visible, status, perms)
VALUES (131, '部门新增', 5, 1, 'F', 0, 0, 'system:dept:add'),
       (132, '部门修改', 5, 2, 'F', 0, 0, 'system:dept:edit'),
       (133, '部门删除', 5, 3, 'F', 0, 0, 'system:dept:remove');

-- 超级管理员角色关联全部菜单（冗余配置，实际鉴权时超管直接放行）
INSERT IGNORE INTO sys_role_menu (role_id, menu_id) VALUES
  (1, 1), (1, 2), (1, 3), (1, 4), (1, 5),
  (1, 101), (1, 102), (1, 103), (1, 104),
  (1, 111), (1, 112), (1, 113), (1, 114),
  (1, 121), (1, 122), (1, 123),
  (1, 131), (1, 132), (1, 133);

-- 常用字典
INSERT IGNORE INTO sys_dict_type (dict_name, dict_type, status, remark) VALUES
  ('用户性别', 'sys_user_sex', 0, '用户性别列表'),
  ('通用状态', 'sys_common_status', 0, '启用/停用'),
  ('数据范围', 'sys_data_scope', 0, '角色数据权限范围');

INSERT IGNORE INTO sys_dict_data (dict_sort, dict_label, dict_value, dict_type, is_default, status) VALUES
  (1, '男', '0', 'sys_user_sex', 'Y', 0),
  (2, '女', '1', 'sys_user_sex', 'N', 0),
  (3, '未知', '2', 'sys_user_sex', 'N', 0),
  (1, '正常', '0', 'sys_common_status', 'Y', 0),
  (2, '停用', '1', 'sys_common_status', 'N', 0),
  (1, '全部数据', '1', 'sys_data_scope', 'N', 0),
  (2, '自定义部门', '2', 'sys_data_scope', 'N', 0),
  (3, '本部门', '3', 'sys_data_scope', 'N', 0),
  (4, '本部门及以下', '4', 'sys_data_scope', 'N', 0),
  (5, '仅本人', '5', 'sys_data_scope', 'Y', 0);

INSERT IGNORE INTO sys_config (config_name, config_key, config_value, config_type, remark) VALUES
  ('系统名称', 'sys.app.name', '企业内部管理系统', 'Y', ''),
  ('密码有效期天数', 'sys.password.expire.days', '90', 'Y', '0 表示不限制'),
  ('验证码开关', 'sys.captcha.enabled', 'true', 'Y', '是否开启图形验证码');

