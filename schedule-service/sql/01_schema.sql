-- =============================================================
-- 实验项目2：MES 智能排产模块数据库
-- DB: bag_mes_sched  Engine: InnoDB  Charset: utf8mb4
-- =============================================================
DROP DATABASE IF EXISTS bag_mes_sched;
CREATE DATABASE bag_mes_sched
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;
USE bag_mes_sched;
SET NAMES utf8mb4;

CREATE TABLE mes_work_order (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '工单主键',
  order_no     VARCHAR(32)  NOT NULL COMMENT '工单号',
  product_name VARCHAR(100) NOT NULL COMMENT '产品名称',
  quantity     INT UNSIGNED NOT NULL COMMENT '计划数量',
  priority     TINYINT UNSIGNED NOT NULL DEFAULT 2 COMMENT '1特急 2普通 3低',
  due_date     DATETIME     NOT NULL COMMENT '交期',
  status       VARCHAR(20)  NOT NULL DEFAULT 'RELEASED' COMMENT 'RELEASED/SCHEDULED/CLOSED',
  created_at   DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_wo_priority_due (priority, due_date),
  KEY idx_wo_status (status)
) ENGINE=InnoDB COMMENT='排产工单';

CREATE TABLE mes_process (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  process_code      VARCHAR(32) NOT NULL,
  process_name      VARCHAR(64) NOT NULL,
  capability_code   VARCHAR(32) NOT NULL COMMENT '所需产线能力',
  standard_minutes  DECIMAL(8,2) NOT NULL COMMENT '单件标准工时（分钟）',
  PRIMARY KEY (id),
  UNIQUE KEY uk_process_code (process_code),
  KEY idx_process_capability (capability_code)
) ENGINE=InnoDB COMMENT='工序字典';

CREATE TABLE mes_work_order_process (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  work_order_id BIGINT UNSIGNED NOT NULL,
  process_id   BIGINT UNSIGNED NOT NULL,
  seq_no       SMALLINT UNSIGNED NOT NULL COMMENT '工序顺序 10/20/30/40',
  plan_qty     INT UNSIGNED NOT NULL,
  status       VARCHAR(20) NOT NULL DEFAULT 'PENDING',
  PRIMARY KEY (id),
  UNIQUE KEY uk_wop_seq (work_order_id, seq_no),
  KEY idx_wop_process (process_id),
  CONSTRAINT fk_wop_order FOREIGN KEY (work_order_id) REFERENCES mes_work_order (id),
  CONSTRAINT fk_wop_process FOREIGN KEY (process_id) REFERENCES mes_process (id)
) ENGINE=InnoDB COMMENT='工单工序';

CREATE TABLE mes_production_line (
  id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  line_code        VARCHAR(32) NOT NULL,
  line_name        VARCHAR(64) NOT NULL,
  capability_code  VARCHAR(32) NOT NULL COMMENT '产线能力编码',
  capacity_per_hour INT UNSIGNED NOT NULL COMMENT '小时产能',
  status           TINYINT NOT NULL DEFAULT 1 COMMENT '1可用 0停用',
  PRIMARY KEY (id),
  UNIQUE KEY uk_line_code (line_code),
  KEY idx_line_capability (capability_code, status)
) ENGINE=InnoDB COMMENT='产线/设备资源';

CREATE TABLE mes_shift (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  line_id         BIGINT UNSIGNED NOT NULL,
  shift_date      DATE NOT NULL,
  start_time      DATETIME NOT NULL,
  end_time        DATETIME NOT NULL,
  capacity_minutes INT UNSIGNED NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_line_shift (line_id, start_time),
  KEY idx_shift_date (shift_date),
  CONSTRAINT fk_shift_line FOREIGN KEY (line_id) REFERENCES mes_production_line (id)
) ENGINE=InnoDB COMMENT='产线班次';

CREATE TABLE mes_schedule_task (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  task_no         VARCHAR(40) NOT NULL,
  task_name       VARCHAR(100) NOT NULL,
  strategy_type   VARCHAR(32) NOT NULL COMMENT 'HYBRID_EDD / EDD / SPT',
  order_scope_json JSON NOT NULL COMMENT '工单范围',
  param_json      JSON NOT NULL COMMENT '策略参数快照',
  status          VARCHAR(20) NOT NULL DEFAULT 'CREATED' COMMENT 'CREATED/RUNNING/SUCCESS/FAILED',
  submitted_by    VARCHAR(64) NOT NULL DEFAULT 'planner',
  submitted_at    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  started_at      DATETIME(3) NULL,
  finished_at     DATETIME(3) NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_task_no (task_no),
  KEY idx_task_status (status, submitted_at)
) ENGINE=InnoDB COMMENT='排产任务';

CREATE TABLE mes_schedule_strategy_param (
  id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  task_id    BIGINT UNSIGNED NOT NULL,
  param_key  VARCHAR(64) NOT NULL,
  param_value VARCHAR(255) NOT NULL,
  data_type  VARCHAR(20) NOT NULL DEFAULT 'STRING',
  PRIMARY KEY (id),
  UNIQUE KEY uk_task_param (task_id, param_key),
  CONSTRAINT fk_param_task FOREIGN KEY (task_id) REFERENCES mes_schedule_task (id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='排产策略参数';

CREATE TABLE mes_schedule_result (
  id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  task_id          BIGINT UNSIGNED NOT NULL,
  result_no        VARCHAR(40) NOT NULL,
  total_orders     INT UNSIGNED NOT NULL,
  scheduled_orders INT UNSIGNED NOT NULL,
  conflict_count   INT UNSIGNED NOT NULL DEFAULT 0,
  makespan_minutes INT UNSIGNED NOT NULL DEFAULT 0,
  avg_utilization  DECIMAL(5,2) NOT NULL DEFAULT 0,
  status           VARCHAR(20) NOT NULL DEFAULT 'SUCCESS',
  created_at       DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_result_no (result_no),
  UNIQUE KEY uk_result_task (task_id),
  CONSTRAINT fk_result_task FOREIGN KEY (task_id) REFERENCES mes_schedule_task (id)
) ENGINE=InnoDB COMMENT='排产结果主表';

CREATE TABLE mes_schedule_detail (
  id                    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  result_id             BIGINT UNSIGNED NOT NULL,
  task_id               BIGINT UNSIGNED NOT NULL,
  work_order_id         BIGINT UNSIGNED NOT NULL,
  work_order_process_id BIGINT UNSIGNED NOT NULL,
  line_id               BIGINT UNSIGNED NULL,
  start_time            DATETIME NULL,
  end_time              DATETIME NULL,
  sequence_no           INT UNSIGNED NOT NULL,
  conflict_flag         TINYINT NOT NULL DEFAULT 0,
  conflict_reason       VARCHAR(255) NULL,
  PRIMARY KEY (id),
  KEY idx_detail_result (result_id),
  KEY idx_detail_order (work_order_id),
  CONSTRAINT fk_detail_result FOREIGN KEY (result_id) REFERENCES mes_schedule_result (id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='排产结果明细';

CREATE USER IF NOT EXISTS 'sched_app'@'localhost' IDENTIFIED BY 'Sched@2026!';
CREATE USER IF NOT EXISTS 'sched_app'@'127.0.0.1' IDENTIFIED BY 'Sched@2026!';
GRANT SELECT, INSERT, UPDATE, DELETE ON bag_mes_sched.* TO 'sched_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON bag_mes_sched.* TO 'sched_app'@'127.0.0.1';
FLUSH PRIVILEGES;
