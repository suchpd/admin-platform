-- =====================================================================
-- V4：同舟多团队协同管控平台 业务表
-- 约定：表前缀 biz_；主键 id BIGINT AUTO_INCREMENT；审计四字段；del_flag 0正常/2删除
-- =====================================================================

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 1. 团队
-- ---------------------------------------------------------------------
CREATE TABLE biz_team (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  name        VARCHAR(100) NOT NULL COMMENT '团队名称',
  description VARCHAR(500) DEFAULT NULL,
  leader_id   BIGINT       DEFAULT NULL COMMENT '负责人 sys_user.user_id',
  network_env VARCHAR(100) DEFAULT NULL COMMENT '网络环境',
  status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/INACTIVE',
  create_by   VARCHAR(64)  DEFAULT NULL,
  create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by   VARCHAR(64)  DEFAULT NULL,
  update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag    TINYINT      NOT NULL DEFAULT 0 COMMENT '0正常 2删除',
  PRIMARY KEY (id),
  UNIQUE KEY uk_team_name (name),
  KEY idx_team_leader (leader_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='业务团队';

CREATE TABLE biz_team_member (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  team_id     BIGINT      NOT NULL,
  user_id     BIGINT      NOT NULL,
  role        VARCHAR(20) NOT NULL DEFAULT 'MEMBER' COMMENT 'LEADER/DEV/TEST/DESIGN/IMPL/MEMBER',
  create_by   VARCHAR(64) DEFAULT NULL,
  create_time DATETIME    DEFAULT CURRENT_TIMESTAMP,
  update_by   VARCHAR(64) DEFAULT NULL,
  update_time DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag    TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_tm_team (team_id),
  KEY idx_tm_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='团队成员';

-- ---------------------------------------------------------------------
-- 2. 项目域
-- ---------------------------------------------------------------------
CREATE TABLE biz_project (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  name            VARCHAR(100)  NOT NULL COMMENT '项目名称',
  code            VARCHAR(50)   NOT NULL COMMENT '项目编码',
  description     VARCHAR(1000) DEFAULT NULL,
  start_date      DATE          DEFAULT NULL,
  end_date        DATE          DEFAULT NULL,
  status          VARCHAR(20)   NOT NULL DEFAULT 'PLANNING' COMMENT 'PLANNING/ACTIVE/COMPLETED/PAUSED',
  manager_id      BIGINT        DEFAULT NULL COMMENT '项目经理',
  progress        DECIMAL(6,2)  NOT NULL DEFAULT 0.00,
  total_tasks     INT           NOT NULL DEFAULT 0,
  completed_tasks INT           NOT NULL DEFAULT 0,
  total_hours     DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  completed_hours DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  create_by       VARCHAR(64)   DEFAULT NULL,
  create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64)   DEFAULT NULL,
  update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag        TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_project_code (code),
  KEY idx_project_status (status),
  KEY idx_project_manager (manager_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目';

CREATE TABLE biz_project_member (
  id          BIGINT      NOT NULL AUTO_INCREMENT,
  project_id  BIGINT      NOT NULL,
  user_id     BIGINT      NOT NULL,
  role        VARCHAR(20) NOT NULL DEFAULT 'MEMBER' COMMENT 'MANAGER/MEMBER',
  joined_at   DATETIME    DEFAULT CURRENT_TIMESTAMP,
  create_by   VARCHAR(64) DEFAULT NULL,
  create_time DATETIME    DEFAULT CURRENT_TIMESTAMP,
  update_by   VARCHAR(64) DEFAULT NULL,
  update_time DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag    TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_pm_project (project_id),
  KEY idx_pm_user (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目成员';

CREATE TABLE biz_milestone (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  project_id      BIGINT        NOT NULL,
  name            VARCHAR(100)  NOT NULL,
  description     VARCHAR(500)  DEFAULT NULL,
  planned_date    DATE          DEFAULT NULL,
  actual_date     DATE          DEFAULT NULL,
  status          VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
  weight          DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  progress        DECIMAL(6,2)  NOT NULL DEFAULT 0.00,
  total_tasks     INT           NOT NULL DEFAULT 0,
  completed_tasks INT           NOT NULL DEFAULT 0,
  total_hours     DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  completed_hours DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  sort_order      INT           NOT NULL DEFAULT 0,
  create_by       VARCHAR(64)   DEFAULT NULL,
  create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64)   DEFAULT NULL,
  update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag        TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_ms_project (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='里程碑';

CREATE TABLE biz_module (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  project_id      BIGINT        NOT NULL,
  parent_id       BIGINT        NOT NULL DEFAULT 0,
  name            VARCHAR(100)  NOT NULL,
  level           TINYINT       NOT NULL DEFAULT 1 COMMENT '1/2/3/4，4为末级',
  phase           VARCHAR(20)   DEFAULT NULL,
  description     VARCHAR(500)  DEFAULT NULL,
  sort_order      INT           NOT NULL DEFAULT 0,
  progress        DECIMAL(6,2)  NOT NULL DEFAULT 0.00,
  total_tasks     INT           NOT NULL DEFAULT 0,
  completed_tasks INT           NOT NULL DEFAULT 0,
  total_hours     DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  completed_hours DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  create_by       VARCHAR(64)   DEFAULT NULL,
  create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64)   DEFAULT NULL,
  update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag        TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_mod_project (project_id, parent_id),
  KEY idx_mod_phase (project_id, phase)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目模块树';

-- ---------------------------------------------------------------------
-- 3. 迭代与任务域
-- ---------------------------------------------------------------------
CREATE TABLE biz_iteration (
  id           BIGINT        NOT NULL AUTO_INCREMENT,
  project_id   BIGINT        NOT NULL,
  name         VARCHAR(100)  NOT NULL,
  description  VARCHAR(1000) DEFAULT NULL,
  start_date   DATE          DEFAULT NULL,
  end_date     DATE          DEFAULT NULL,
  status       VARCHAR(20)   NOT NULL DEFAULT 'planning' COMMENT 'planning/ongoing/ended',
  prev_iter_id BIGINT        DEFAULT NULL,
  next_iter_id BIGINT        DEFAULT NULL,
  start_time   DATETIME      DEFAULT NULL,
  end_time     DATETIME      DEFAULT NULL,
  closed_by    VARCHAR(64)   DEFAULT NULL,
  closed_at    DATETIME      DEFAULT NULL,
  create_by    VARCHAR(64)   DEFAULT NULL,
  create_time  DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by    VARCHAR(64)   DEFAULT NULL,
  update_time  DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag     TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_iter_project (project_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='迭代';

CREATE TABLE biz_task (
  id                  BIGINT        NOT NULL AUTO_INCREMENT,
  project_id          BIGINT        NOT NULL,
  iteration_id        BIGINT        DEFAULT NULL,
  milestone_id        BIGINT        DEFAULT NULL,
  module_id           BIGINT        DEFAULT NULL,
  phase               VARCHAR(20)   DEFAULT NULL,
  parent_id           BIGINT        NOT NULL DEFAULT 0,
  title               VARCHAR(200)  NOT NULL,
  description         TEXT,
  assignee_id         BIGINT        DEFAULT NULL,
  team_id             BIGINT        DEFAULT NULL,
  priority            VARCHAR(20)   NOT NULL DEFAULT 'MEDIUM',
  status              VARCHAR(20)   NOT NULL DEFAULT 'TODO',
  weight              DECIMAL(10,2) DEFAULT NULL,
  progress            DECIMAL(6,2)  NOT NULL DEFAULT 0.00,
  estimated_hours     DECIMAL(10,2) DEFAULT NULL,
  actual_hours        DECIMAL(10,2) DEFAULT NULL,
  start_date          DATE          DEFAULT NULL,
  due_date            DATE          DEFAULT NULL,
  completed_at        DATETIME      DEFAULT NULL,
  progress_updated_at DATETIME      DEFAULT NULL,
  version             INT           NOT NULL DEFAULT 0,
  create_by           VARCHAR(64)   DEFAULT NULL,
  create_time         DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by           VARCHAR(64)   DEFAULT NULL,
  update_time         DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag            TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_task_project (project_id, status),
  KEY idx_task_iteration (iteration_id),
  KEY idx_task_assignee (assignee_id, status),
  KEY idx_task_team (team_id, status),
  KEY idx_task_module (module_id),
  KEY idx_task_milestone (milestone_id),
  KEY idx_task_completed (completed_at),
  KEY idx_task_due (due_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务';

CREATE TABLE biz_task_iteration_binding (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  task_id          BIGINT       NOT NULL,
  iteration_id     BIGINT       NOT NULL,
  planned_progress DECIMAL(6,2) NOT NULL DEFAULT 0.00,
  create_by        VARCHAR(64)  DEFAULT NULL,
  create_time      DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by        VARCHAR(64)  DEFAULT NULL,
  update_time      DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag         TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_tib_iteration (iteration_id),
  KEY idx_tib_task (task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务-迭代绑定';

CREATE TABLE biz_task_comment (
  id          BIGINT        NOT NULL AUTO_INCREMENT,
  task_id     BIGINT        NOT NULL,
  user_id     BIGINT        NOT NULL,
  content     VARCHAR(1000) NOT NULL,
  create_by   VARCHAR(64)   DEFAULT NULL,
  create_time DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by   VARCHAR(64)   DEFAULT NULL,
  update_time DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag    TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_tc_task (task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务评论';

CREATE TABLE biz_task_log (
  id          BIGINT        NOT NULL AUTO_INCREMENT,
  task_id     BIGINT        NOT NULL,
  user_id     BIGINT        DEFAULT NULL,
  action      VARCHAR(30)   NOT NULL,
  detail      VARCHAR(1000) DEFAULT NULL,
  create_by   VARCHAR(64)   DEFAULT NULL,
  create_time DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by   VARCHAR(64)   DEFAULT NULL,
  update_time DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag    TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_tl_task (task_id),
  KEY idx_tl_create (create_time),
  KEY idx_tl_user (user_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务操作日志';

CREATE TABLE biz_task_progress_log (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  task_id      BIGINT       NOT NULL,
  user_id      BIGINT       DEFAULT NULL,
  old_progress DECIMAL(6,2) DEFAULT NULL,
  new_progress DECIMAL(6,2) DEFAULT NULL,
  remark       VARCHAR(500) DEFAULT NULL,
  create_by    VARCHAR(64)  DEFAULT NULL,
  create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by    VARCHAR(64)  DEFAULT NULL,
  update_time  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_tpl_task (task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务进度日志';

CREATE TABLE biz_iteration_task_baseline (
  id               BIGINT        NOT NULL AUTO_INCREMENT,
  iteration_id     BIGINT        NOT NULL,
  task_id          BIGINT        NOT NULL,
  title            VARCHAR(200)  DEFAULT NULL,
  status           VARCHAR(20)   DEFAULT NULL,
  priority         VARCHAR(20)   DEFAULT NULL,
  progress         DECIMAL(6,2)  DEFAULT NULL,
  estimated_hours  DECIMAL(10,2) DEFAULT NULL,
  actual_hours     DECIMAL(10,2) DEFAULT NULL,
  weight           DECIMAL(10,2) DEFAULT NULL,
  planned_progress DECIMAL(6,2)  DEFAULT NULL,
  assignee_id      BIGINT        DEFAULT NULL,
  create_by        VARCHAR(64)   DEFAULT NULL,
  create_time      DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by        VARCHAR(64)   DEFAULT NULL,
  update_time      DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag         TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_itb_iteration (iteration_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='迭代任务基线快照';

CREATE TABLE biz_iteration_task_close_snapshot (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  iteration_id    BIGINT        NOT NULL,
  task_id         BIGINT        NOT NULL,
  title           VARCHAR(200)  DEFAULT NULL,
  status          VARCHAR(20)   DEFAULT NULL,
  priority        VARCHAR(20)   DEFAULT NULL,
  progress        DECIMAL(6,2)  DEFAULT NULL,
  estimated_hours DECIMAL(10,2) DEFAULT NULL,
  actual_hours    DECIMAL(10,2) DEFAULT NULL,
  weight          DECIMAL(10,2) DEFAULT NULL,
  assignee_id     BIGINT        DEFAULT NULL,
  create_by       VARCHAR(64)   DEFAULT NULL,
  create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64)   DEFAULT NULL,
  update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag        TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_itc_iteration (iteration_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='迭代任务结案快照';

CREATE TABLE biz_iteration_progress_snapshot (
  id               BIGINT        NOT NULL AUTO_INCREMENT,
  iteration_id     BIGINT        NOT NULL,
  snapshot_type    VARCHAR(10)   NOT NULL COMMENT 'START/END',
  dimension_type   VARCHAR(20)   NOT NULL COMMENT 'PROJECT/PHASE/LEVEL1/LEVEL2/LEVEL3/LEAF/TASK',
  dimension_value  VARCHAR(200)  DEFAULT NULL,
  parent_dimension VARCHAR(200)  DEFAULT NULL,
  start_progress   DECIMAL(6,2)  DEFAULT NULL,
  end_progress     DECIMAL(6,2)  DEFAULT NULL,
  planned_progress DECIMAL(6,2)  DEFAULT NULL,
  actual_progress  DECIMAL(6,2)  DEFAULT NULL,
  task_count       INT           DEFAULT 0,
  completed_count  INT           DEFAULT 0,
  estimated_hours  DECIMAL(10,2) DEFAULT 0.00,
  actual_hours     DECIMAL(10,2) DEFAULT 0.00,
  count_progress   DECIMAL(6,2)  DEFAULT NULL,
  task_id          BIGINT        DEFAULT NULL,
  baseline_progress DECIMAL(6,2) DEFAULT NULL,
  create_by        VARCHAR(64)   DEFAULT NULL,
  create_time      DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by        VARCHAR(64)   DEFAULT NULL,
  update_time      DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag         TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_snapshot_iteration (iteration_id, snapshot_type, del_flag),
  KEY idx_snapshot_dimension (dimension_type, dimension_value),
  KEY idx_snapshot_task (task_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='迭代进度快照';

CREATE TABLE biz_task_statistics (
  id               BIGINT        NOT NULL AUTO_INCREMENT,
  project_id       BIGINT        NOT NULL,
  dimension_type   VARCHAR(20)   NOT NULL,
  dimension_value  VARCHAR(100)  NOT NULL,
  task_count       INT           NOT NULL DEFAULT 0,
  completed_count  INT           NOT NULL DEFAULT 0,
  total_hours      DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  completed_hours  DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  weighted_progress DECIMAL(6,2) NOT NULL DEFAULT 0.00,
  count_progress   DECIMAL(6,2)  NOT NULL DEFAULT 0.00,
  create_by        VARCHAR(64)   DEFAULT NULL,
  create_time      DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by        VARCHAR(64)   DEFAULT NULL,
  update_time      DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag         TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_ts_project (project_id, dimension_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务统计缓存';

CREATE TABLE biz_weight_config (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  config_type  VARCHAR(30)  NOT NULL,
  config_key   VARCHAR(50)  NOT NULL,
  config_value VARCHAR(50)  NOT NULL,
  config_level VARCHAR(20)  NOT NULL DEFAULT 'GLOBAL',
  target_id    BIGINT       NOT NULL DEFAULT 0,
  description  VARCHAR(255) DEFAULT NULL,
  create_by    VARCHAR(64)  DEFAULT NULL,
  create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by    VARCHAR(64)  DEFAULT NULL,
  update_time  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_wc (config_type, config_key, config_level, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='权重与进度配置';

CREATE TABLE biz_task_dependency (
  id             BIGINT      NOT NULL AUTO_INCREMENT,
  task_id        BIGINT      NOT NULL,
  predecessor_id BIGINT      NOT NULL,
  type           VARCHAR(20) NOT NULL DEFAULT 'FS',
  create_by      VARCHAR(64) DEFAULT NULL,
  create_time    DATETIME    DEFAULT CURRENT_TIMESTAMP,
  update_by      VARCHAR(64) DEFAULT NULL,
  update_time    DATETIME    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag       TINYINT     NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_td_task (task_id),
  KEY idx_td_pred (predecessor_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='任务依赖';

CREATE TABLE biz_cross_team_dependency (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  project_id   BIGINT       NOT NULL,
  task_id      BIGINT       NOT NULL,
  from_team_id BIGINT       NOT NULL,
  to_team_id   BIGINT       NOT NULL,
  description  VARCHAR(500) DEFAULT NULL,
  status       VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
  handled_by   VARCHAR(64)  DEFAULT NULL,
  handled_at   DATETIME     DEFAULT NULL,
  create_by    VARCHAR(64)  DEFAULT NULL,
  create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by    VARCHAR(64)  DEFAULT NULL,
  update_time  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_ctd_project (project_id),
  KEY idx_ctd_to_team (to_team_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='跨团队依赖';

-- ---------------------------------------------------------------------
-- 4. 协同域
-- ---------------------------------------------------------------------
CREATE TABLE biz_trial_feedback (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  feedback_no     VARCHAR(32)  NOT NULL,
  project_id      BIGINT       DEFAULT NULL,
  app_name        VARCHAR(100) DEFAULT NULL,
  menu_name       VARCHAR(100) DEFAULT NULL,
  content         TEXT,
  feedback_type   VARCHAR(10)  NOT NULL DEFAULT 'BUG',
  reporter        VARCHAR(50)  DEFAULT NULL,
  report_unit     VARCHAR(100) DEFAULT NULL,
  report_time     DATETIME     DEFAULT NULL,
  handle_status   VARCHAR(500) DEFAULT NULL,
  track_status    VARCHAR(20)  NOT NULL DEFAULT '未处理',
  create_by       VARCHAR(64)  DEFAULT NULL,
  create_time     DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64)  DEFAULT NULL,
  update_time     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag        TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_fb_no (feedback_no),
  KEY idx_fb_project (project_id),
  KEY idx_fb_type (feedback_type),
  KEY idx_fb_track (track_status),
  KEY idx_fb_time (report_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试运行反馈';

CREATE TABLE biz_document (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  name            VARCHAR(200)  NOT NULL,
  description     VARCHAR(1000) DEFAULT NULL,
  project_id      BIGINT        NOT NULL,
  category        VARCHAR(20)   NOT NULL DEFAULT 'OTHER',
  file_path       VARCHAR(500)  DEFAULT NULL,
  file_size       BIGINT        NOT NULL DEFAULT 0,
  file_type       VARCHAR(50)   DEFAULT NULL,
  storage_type    VARCHAR(20)   NOT NULL DEFAULT 'local',
  security_level  VARCHAR(20)   DEFAULT NULL,
  current_version INT           NOT NULL DEFAULT 0,
  uploader_id     BIGINT        DEFAULT NULL,
  status          TINYINT       NOT NULL DEFAULT 0 COMMENT '0草稿 1已发布 2已归档',
  review_status   VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
  review_comment  VARCHAR(500)  DEFAULT NULL,
  reviewer_id     BIGINT        DEFAULT NULL,
  reviewed_at     DATETIME      DEFAULT NULL,
  create_by       VARCHAR(64)   DEFAULT NULL,
  create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64)   DEFAULT NULL,
  update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag        TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_doc_project (project_id),
  KEY idx_doc_category (category),
  KEY idx_doc_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档';

CREATE TABLE biz_document_version (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  document_id  BIGINT       NOT NULL,
  version      INT          NOT NULL,
  note         VARCHAR(500) DEFAULT NULL,
  file_path    VARCHAR(500) NOT NULL,
  file_size    BIGINT       NOT NULL DEFAULT 0,
  file_type    VARCHAR(50)  DEFAULT NULL,
  storage_type VARCHAR(20)  NOT NULL DEFAULT 'local',
  uploader_id  BIGINT       DEFAULT NULL,
  create_by    VARCHAR(64)  DEFAULT NULL,
  create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by    VARCHAR(64)  DEFAULT NULL,
  update_time  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_dv_doc_version (document_id, version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档版本';

CREATE TABLE biz_document_change_notice (
  id          BIGINT    NOT NULL AUTO_INCREMENT,
  document_id BIGINT    NOT NULL,
  version     INT       DEFAULT NULL,
  user_id     BIGINT    NOT NULL,
  is_read     TINYINT   NOT NULL DEFAULT 0,
  create_by   VARCHAR(64) DEFAULT NULL,
  create_time DATETIME  DEFAULT CURRENT_TIMESTAMP,
  update_by   VARCHAR(64) DEFAULT NULL,
  update_time DATETIME  DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag    TINYINT   NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_dcn_user (user_id, is_read)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='文档变更通知';

CREATE TABLE biz_weekly_report (
  id              BIGINT       NOT NULL AUTO_INCREMENT,
  project_id      BIGINT       NOT NULL,
  user_id         BIGINT       NOT NULL,
  week_start      DATE         NOT NULL,
  week_end        DATE         NOT NULL,
  content         TEXT,
  plan_content    TEXT,
  risk_content    TEXT,
  status          VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
  approved_by     VARCHAR(64)  DEFAULT NULL,
  approved_at     DATETIME     DEFAULT NULL,
  approve_comment VARCHAR(500) DEFAULT NULL,
  create_by       VARCHAR(64)  DEFAULT NULL,
  create_time     DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64)  DEFAULT NULL,
  update_time     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag        TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_wr_project (project_id),
  KEY idx_wr_user (user_id, week_start),
  KEY idx_wr_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='周报';

CREATE TABLE biz_meeting_minutes (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  project_id   BIGINT       DEFAULT NULL,
  title        VARCHAR(200) NOT NULL,
  meeting_time DATETIME     DEFAULT NULL,
  location     VARCHAR(200) DEFAULT NULL,
  attendees    VARCHAR(500) DEFAULT NULL,
  content      TEXT,
  decisions    TEXT,
  create_by    VARCHAR(64)  DEFAULT NULL,
  create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by    VARCHAR(64)  DEFAULT NULL,
  update_time  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_mm_project (project_id),
  KEY idx_mm_time (meeting_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会议纪要';

CREATE TABLE biz_knowledge_category (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  name        VARCHAR(100) NOT NULL,
  sort_order  INT          NOT NULL DEFAULT 0,
  create_by   VARCHAR(64)  DEFAULT NULL,
  create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by   VARCHAR(64)  DEFAULT NULL,
  update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag    TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库分类';

CREATE TABLE biz_knowledge_article (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  category_id BIGINT       DEFAULT NULL,
  title       VARCHAR(200) NOT NULL,
  content     LONGTEXT,
  author_id   BIGINT       DEFAULT NULL,
  like_count  INT          NOT NULL DEFAULT 0,
  view_count  INT          NOT NULL DEFAULT 0,
  status      TINYINT      NOT NULL DEFAULT 0,
  create_by   VARCHAR(64)  DEFAULT NULL,
  create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by   VARCHAR(64)  DEFAULT NULL,
  update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag    TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_ka_category (category_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='知识库文章';

CREATE TABLE biz_notification (
  id          BIGINT        NOT NULL AUTO_INCREMENT,
  user_id     BIGINT        NOT NULL,
  title       VARCHAR(200)  NOT NULL,
  content     VARCHAR(1000) DEFAULT NULL,
  type        VARCHAR(20)   NOT NULL DEFAULT 'SYSTEM',
  biz_type    VARCHAR(30)   DEFAULT NULL,
  biz_id      BIGINT        DEFAULT NULL,
  link        VARCHAR(300)  DEFAULT NULL,
  is_read     TINYINT       NOT NULL DEFAULT 0,
  read_time   DATETIME      DEFAULT NULL,
  create_by   VARCHAR(64)   DEFAULT NULL,
  create_time DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by   VARCHAR(64)   DEFAULT NULL,
  update_time DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag    TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_noti_user (user_id, is_read, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站内通知';

-- ---------------------------------------------------------------------
-- 5. 会议域
-- ---------------------------------------------------------------------
CREATE TABLE biz_meeting_room (
  id          BIGINT       NOT NULL AUTO_INCREMENT,
  name        VARCHAR(100) NOT NULL,
  capacity    INT          DEFAULT NULL,
  building    VARCHAR(100) DEFAULT NULL,
  floor       VARCHAR(20)  DEFAULT NULL,
  open_start  TIME         DEFAULT '08:00:00',
  open_end    TIME         DEFAULT '23:00:00',
  equipments  VARCHAR(500) DEFAULT NULL,
  status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
  description VARCHAR(500) DEFAULT NULL,
  create_by   VARCHAR(64)  DEFAULT NULL,
  create_time DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by   VARCHAR(64)  DEFAULT NULL,
  update_time DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag    TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mr_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会议室';

CREATE TABLE biz_meeting_reservation (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  room_id      BIGINT       NOT NULL,
  user_id      BIGINT       NOT NULL,
  start_time   DATETIME     NOT NULL,
  end_time     DATETIME     NOT NULL,
  subject      VARCHAR(200) NOT NULL,
  attendees    VARCHAR(500) DEFAULT NULL,
  remark       VARCHAR(500) DEFAULT NULL,
  status       VARCHAR(20)  NOT NULL DEFAULT 'CONFIRMED',
  cancelled_by VARCHAR(64)  DEFAULT NULL,
  cancelled_at DATETIME     DEFAULT NULL,
  create_by    VARCHAR(64)  DEFAULT NULL,
  create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by    VARCHAR(64)  DEFAULT NULL,
  update_time  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_mres_room_time (room_id, start_time, end_time),
  KEY idx_mres_user (user_id, status),
  KEY idx_mres_status_time (status, start_time, end_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会议室预约';

CREATE TABLE biz_meeting_config (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  config_key   VARCHAR(50)  NOT NULL,
  config_value VARCHAR(50)  NOT NULL,
  config_name  VARCHAR(100) DEFAULT NULL,
  description  VARCHAR(255) DEFAULT NULL,
  create_by    VARCHAR(64)  DEFAULT NULL,
  create_time  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  update_by    VARCHAR(64)  DEFAULT NULL,
  update_time  DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag     TINYINT      NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_mc_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='会议室预约配置';

-- ---------------------------------------------------------------------
-- 6. 保留（P2）
-- ---------------------------------------------------------------------
CREATE TABLE biz_progress_snapshot (
  id              BIGINT        NOT NULL AUTO_INCREMENT,
  project_id      BIGINT        NOT NULL,
  snapshot_date   DATE          NOT NULL,
  progress        DECIMAL(6,2)  NOT NULL DEFAULT 0.00,
  task_count      INT           NOT NULL DEFAULT 0,
  completed_count INT           NOT NULL DEFAULT 0,
  total_hours     DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  completed_hours DECIMAL(10,2) NOT NULL DEFAULT 0.00,
  create_by       VARCHAR(64)   DEFAULT NULL,
  create_time     DATETIME      DEFAULT CURRENT_TIMESTAMP,
  update_by       VARCHAR(64)   DEFAULT NULL,
  update_time     DATETIME      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  del_flag        TINYINT       NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_ps_project (project_id, snapshot_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目级进度快照（保留）';

-- ---------------------------------------------------------------------
-- 7. 默认配置数据
-- ---------------------------------------------------------------------
INSERT IGNORE INTO biz_weight_config (config_type, config_key, config_value, config_level, target_id, description) VALUES
('PRIORITY_COEFF', 'URGENT', '1.50', 'GLOBAL', 0, '优先级系数-紧急'),
('PRIORITY_COEFF', 'HIGH', '1.20', 'GLOBAL', 0, '优先级系数-高'),
('PRIORITY_COEFF', 'MEDIUM', '1.00', 'GLOBAL', 0, '优先级系数-中'),
('PRIORITY_COEFF', 'LOW', '0.70', 'GLOBAL', 0, '优先级系数-低'),
('PROGRESS_CALC', 'BASE_HOURS', '0.50', 'GLOBAL', 0, '工时为0或空时的基准工时'),
('PROGRESS_WEIGHT', 'ESTIMATED_HOURS_PERCENT', '60', 'GLOBAL', 0, '进度权重-工时占比'),
('PROGRESS_WEIGHT', 'TASK_COUNT_PERCENT', '25', 'GLOBAL', 0, '进度权重-任务数占比'),
('PROGRESS_WEIGHT', 'WEIGHT_PERCENT', '15', 'GLOBAL', 0, '进度权重-权重占比'),
('PRIORITY_DEFAULT', 'HIGH', '3', 'GLOBAL', 0, '优先级默认内码-高'),
('PRIORITY_DEFAULT', 'MEDIUM', '2', 'GLOBAL', 0, '优先级默认内码-中'),
('PRIORITY_DEFAULT', 'LOW', '1', 'GLOBAL', 0, '优先级默认内码-低');

INSERT IGNORE INTO biz_meeting_config (config_key, config_value, config_name, description) VALUES
('GRANULARITY_MINUTES', '15', '时间粒度（分钟）', '开始/结束时间需为其整数倍且秒为0'),
('MIN_DURATION_MINUTES', '15', '最短预约时长（分钟）', ''),
('MAX_DURATION_HOURS', '24', '最长预约时长（小时）', ''),
('BUFFER_MINUTES', '15', '提前预约缓冲（分钟）', '新建预约开始时间需晚于当前时间+缓冲'),
('MAX_ADVANCE_DAYS', '5', '最大提前预约天数', ''),
('MAX_ACTIVE_RESERVATIONS', '10', '单用户最大活跃预约数', 'CONFIRMED + IN_PROGRESS');