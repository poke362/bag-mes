-- =============================================================
-- 箱包 MES 系统数据库设计 · 核心表 DDL
-- DB: bag_mes    Engine: InnoDB    Charset: utf8mb4
-- 说明：业务表统一使用 mes_ 前缀，权限表使用 sys_ 前缀。
--       工单/报工按自然月水平分表，本脚本给出主表与 2026-11 分表示例。
-- =============================================================
DROP DATABASE IF EXISTS bag_mes;
CREATE DATABASE bag_mes
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;
USE bag_mes;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- -------------------------------------------------------------
-- 1. 班组
-- -------------------------------------------------------------
CREATE TABLE mes_team (
  id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '班组主键',
  team_code     VARCHAR(32)  NOT NULL COMMENT '班组编码',
  team_name     VARCHAR(64)  NOT NULL COMMENT '班组名称',
  workshop      VARCHAR(64)  NOT NULL COMMENT '所属车间',
  leader_emp_id BIGINT UNSIGNED NULL COMMENT '班组长员工ID（逻辑外键，避免与员工表循环依赖）',
  status        TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  created_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at    DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_team_code (team_code),
  KEY idx_team_workshop (workshop),
  KEY idx_team_leader (leader_emp_id)
) ENGINE=InnoDB COMMENT='生产班组';

-- -------------------------------------------------------------
-- 2. 员工
-- -------------------------------------------------------------
CREATE TABLE mes_employee (
  id                BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '员工主键',
  emp_no            VARCHAR(32)  NOT NULL COMMENT '工号',
  emp_name          VARCHAR(64)  NOT NULL COMMENT '姓名',
  team_id           BIGINT UNSIGNED NOT NULL COMMENT '所属班组',
  skill_level       VARCHAR(8)   NOT NULL DEFAULT 'P1' COMMENT '技能等级 P1-P5',
  skill_coefficient DECIMAL(5,4) NOT NULL DEFAULT 1.0000 COMMENT '计件技能系数，范围 0.80-1.30',
  entry_date        DATE         NULL COMMENT '入职日期',
  status            TINYINT      NOT NULL DEFAULT 1 COMMENT '1在职 0离职',
  created_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at        DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_emp_no (emp_no),
  KEY idx_emp_team (team_id),
  CONSTRAINT fk_emp_team FOREIGN KEY (team_id) REFERENCES mes_team (id),
  CONSTRAINT ck_emp_coef CHECK (skill_coefficient BETWEEN 0.80 AND 1.30)
) ENGINE=InnoDB COMMENT='员工主数据';

-- -------------------------------------------------------------
-- 3. 工序（工艺字典）
-- -------------------------------------------------------------
CREATE TABLE mes_process (
  id               BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '工序主键',
  process_code     VARCHAR(32)  NOT NULL COMMENT '工序编码',
  process_name     VARCHAR(64)  NOT NULL COMMENT '工序名称',
  process_type     VARCHAR(20)  NOT NULL COMMENT 'CUTTING/EDGE/SEWING/ASSEMBLY/QC/PACKING',
  standard_minutes DECIMAL(8,2) NOT NULL DEFAULT 0 COMMENT '标准工时（分钟/件）',
  unit_price       DECIMAL(10,4) NOT NULL DEFAULT 0 COMMENT '基准计件单价（元/件）',
  quality_standard VARCHAR(255) NULL COMMENT '质量验收标准',
  status           TINYINT      NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
  created_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_process_code (process_code),
  KEY idx_process_type (process_type),
  CONSTRAINT ck_process_price CHECK (unit_price >= 0)
) ENGINE=InnoDB COMMENT='工序与计件单价';

-- -------------------------------------------------------------
-- 4. 工单主表（热表 / 按月水平分表的主表模板）
-- -------------------------------------------------------------
CREATE TABLE mes_work_order (
  id               BIGINT UNSIGNED NOT NULL COMMENT '雪花ID，保证跨分片唯一，不使用自增',
  order_no         VARCHAR(32)  NOT NULL COMMENT '工单号',
  order_month      CHAR(6)      NOT NULL COMMENT '分片键 YYYYMM，创建后不可变',
  product_code     VARCHAR(32)  NOT NULL COMMENT '产品编码',
  product_name     VARCHAR(100) NOT NULL COMMENT '产品名称',
  plan_qty         INT UNSIGNED NOT NULL COMMENT '计划数量',
  completed_qty    INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '合格完成数量',
  defect_qty       INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '不良数量',
  priority         TINYINT      NOT NULL DEFAULT 2 COMMENT '1紧急 2普通 3低',
  status           VARCHAR(20)  NOT NULL DEFAULT 'CREATED' COMMENT 'CREATED/RELEASED/IN_PROGRESS/PAUSED/COMPLETED/CLOSED',
  team_id          BIGINT UNSIGNED NULL COMMENT '承制班组',
  plan_start_date  DATE         NULL,
  plan_end_date    DATE         NULL,
  actual_start_at  DATETIME(3)  NULL,
  actual_end_at    DATETIME(3)  NULL,
  version          INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  created_by       BIGINT UNSIGNED NOT NULL COMMENT '创建人 sys_user.id',
  created_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_order_no (order_no),
  KEY idx_wo_month_status (order_month, status),
  KEY idx_wo_team_status (team_id, status),
  KEY idx_wo_plan_end (plan_end_date),
  CONSTRAINT fk_wo_team FOREIGN KEY (team_id) REFERENCES mes_team (id),
  CONSTRAINT ck_wo_qty CHECK (completed_qty >= 0 AND defect_qty >= 0 AND plan_qty > 0)
) ENGINE=InnoDB COMMENT='工单主表（热数据，线上保留12个月）';

-- 4.1 工单扩展表（垂直拆分：低频、宽字段）
CREATE TABLE mes_work_order_ext (
  work_order_id    BIGINT UNSIGNED NOT NULL COMMENT '工单ID，与主表1:1',
  customer_name    VARCHAR(100) NULL COMMENT '客户名称',
  sales_order_no   VARCHAR(64)  NULL COMMENT '销售订单号',
  style_no         VARCHAR(64)  NULL COMMENT '款号',
  color            VARCHAR(64)  NULL COMMENT '颜色/配色',
  tech_requirements TEXT        NULL COMMENT '工艺与技术要求',
  attachment_json  JSON         NULL COMMENT '工艺图纸、附件元数据',
  special_note     VARCHAR(500) NULL COMMENT '特殊说明',
  created_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at       DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (work_order_id),
  KEY idx_wo_ext_sales (sales_order_no),
  CONSTRAINT fk_wo_ext FOREIGN KEY (work_order_id) REFERENCES mes_work_order (id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='工单扩展表（垂直拆分）';

-- 4.2 工单统计表（垂直拆分：高频汇总，避免每次扫明细）
CREATE TABLE mes_work_order_stat (
  work_order_id     BIGINT UNSIGNED NOT NULL,
  reported_qty      INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '累计报工合格数',
  inspected_qty     INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '累计质检数',
  issued_material_cnt INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '领料行数',
  last_report_at    DATETIME(3) NULL,
  updated_at        DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (work_order_id),
  CONSTRAINT fk_wo_stat FOREIGN KEY (work_order_id) REFERENCES mes_work_order (id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='工单统计表（垂直拆分）';

-- 4.3 2026-11 工单月分表示例（结构与主表一致，去掉跨表外键）
CREATE TABLE mes_work_order_202611 LIKE mes_work_order;
ALTER TABLE mes_work_order_202611 COMMENT='工单月分表 2026-11';

-- -------------------------------------------------------------
-- 5. 工单工序（工单与工序的多对多关联，保存单价快照）
-- -------------------------------------------------------------
CREATE TABLE mes_work_order_process (
  id                 BIGINT UNSIGNED NOT NULL COMMENT '雪花ID，保证跨分片唯一',
  work_order_id      BIGINT UNSIGNED NOT NULL,
  process_id         BIGINT UNSIGNED NOT NULL,
  seq_no             SMALLINT UNSIGNED NOT NULL COMMENT '工序顺序号，10/20/30...',
  plan_qty           INT UNSIGNED NOT NULL,
  completed_qty      INT UNSIGNED NOT NULL DEFAULT 0,
  unit_price_snapshot DECIMAL(10,4) NOT NULL COMMENT '派工时单价快照，后续调价不影响已派工单',
  assigned_employee_id BIGINT UNSIGNED NULL COMMENT '指定操作工',
  status             VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/READY/IN_PROGRESS/DONE/PAUSED',
  start_at           DATETIME(3) NULL,
  end_at             DATETIME(3) NULL,
  version            INT UNSIGNED NOT NULL DEFAULT 0,
  created_at         DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at         DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_wop_order_seq (work_order_id, seq_no),
  KEY idx_wop_process (process_id),
  KEY idx_wop_emp_status (assigned_employee_id, status),
  CONSTRAINT fk_wop_order FOREIGN KEY (work_order_id) REFERENCES mes_work_order (id),
  CONSTRAINT fk_wop_process FOREIGN KEY (process_id) REFERENCES mes_process (id),
  CONSTRAINT fk_wop_emp FOREIGN KEY (assigned_employee_id) REFERENCES mes_employee (id),
  CONSTRAINT ck_wop_qty CHECK (plan_qty > 0 AND completed_qty >= 0)
) ENGINE=InnoDB COMMENT='工单工序绑定表';

-- -------------------------------------------------------------
-- 6. 物料
-- -------------------------------------------------------------
CREATE TABLE mes_material (
  id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  material_code VARCHAR(32) NOT NULL,
  material_name VARCHAR(100) NOT NULL,
  category     VARCHAR(32)  NOT NULL COMMENT '面料/五金/拉链/辅料/包装',
  spec         VARCHAR(120) NULL COMMENT '规格型号',
  unit         VARCHAR(16)  NOT NULL COMMENT '计量单位',
  unit_cost    DECIMAL(12,4) NOT NULL DEFAULT 0,
  safety_stock DECIMAL(14,3) NOT NULL DEFAULT 0,
  status       TINYINT NOT NULL DEFAULT 1,
  created_at   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at   DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_material_code (material_code),
  KEY idx_material_category (category)
) ENGINE=InnoDB COMMENT='物料主数据';

-- -------------------------------------------------------------
-- 7. 库存（物料 + 仓库 + 批次）
-- -------------------------------------------------------------
CREATE TABLE mes_inventory (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  material_id    BIGINT UNSIGNED NOT NULL,
  warehouse_code VARCHAR(32) NOT NULL,
  batch_no       VARCHAR(64) NOT NULL DEFAULT 'DEFAULT',
  available_qty  DECIMAL(14,3) NOT NULL DEFAULT 0 COMMENT '可用库存',
  locked_qty     DECIMAL(14,3) NOT NULL DEFAULT 0 COMMENT '已锁定库存',
  version        INT UNSIGNED NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
  updated_at     DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_inv_mat_wh_batch (material_id, warehouse_code, batch_no),
  KEY idx_inv_warehouse (warehouse_code),
  CONSTRAINT fk_inv_material FOREIGN KEY (material_id) REFERENCES mes_material (id),
  CONSTRAINT ck_inv_qty CHECK (available_qty >= 0 AND locked_qty >= 0)
) ENGINE=InnoDB COMMENT='库存台账';

-- -------------------------------------------------------------
-- 8. 领料单
-- -------------------------------------------------------------
CREATE TABLE mes_material_issue (
  id             BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  issue_no       VARCHAR(32) NOT NULL,
  work_order_id  BIGINT UNSIGNED NOT NULL,
  material_id    BIGINT UNSIGNED NOT NULL,
  warehouse_code VARCHAR(32) NOT NULL,
  batch_no       VARCHAR(64) NOT NULL DEFAULT 'DEFAULT',
  issue_qty      DECIMAL(14,3) NOT NULL,
  issued_by      BIGINT UNSIGNED NOT NULL COMMENT '领料人 sys_user.id',
  issued_at      DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  status         VARCHAR(20) NOT NULL DEFAULT 'ISSUED' COMMENT 'ISSUED/RETURNED/CANCELLED',
  remark         VARCHAR(500) NULL,
  created_at     DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_issue_no (issue_no),
  KEY idx_issue_order (work_order_id),
  KEY idx_issue_material (material_id, warehouse_code),
  CONSTRAINT fk_issue_order FOREIGN KEY (work_order_id) REFERENCES mes_work_order (id),
  CONSTRAINT fk_issue_material FOREIGN KEY (material_id) REFERENCES mes_material (id),
  CONSTRAINT ck_issue_qty CHECK (issue_qty > 0)
) ENGINE=InnoDB COMMENT='领料单';

-- -------------------------------------------------------------
-- 9. 报工明细（计件工资核算的数据源）
-- -------------------------------------------------------------
CREATE TABLE mes_work_report (
  id                  BIGINT UNSIGNED NOT NULL COMMENT '雪花ID，保证跨分片唯一，不使用自增',
  report_no           VARCHAR(32) NOT NULL,
  work_order_id       BIGINT UNSIGNED NOT NULL,
  work_order_process_id BIGINT UNSIGNED NOT NULL,
  employee_id         BIGINT UNSIGNED NOT NULL,
  process_id          BIGINT UNSIGNED NOT NULL,
  report_date         DATE NOT NULL,
  report_month        CHAR(7) NOT NULL COMMENT '报工月份 YYYY-MM，水平分表键',
  qualified_qty       INT UNSIGNED NOT NULL DEFAULT 0,
  defect_qty          INT UNSIGNED NOT NULL DEFAULT 0,
  unit_price_snapshot DECIMAL(10,4) NOT NULL,
  quality_coefficient DECIMAL(5,4) NOT NULL DEFAULT 1.0000 COMMENT '质量系数 0.80-1.00',
  work_hours          DECIMAL(8,2) NOT NULL DEFAULT 0,
  wage_amount         DECIMAL(12,2) NOT NULL COMMENT '合格数×单价×质量系数（未乘技能系数）',
  status              VARCHAR(20) NOT NULL DEFAULT 'SUBMITTED' COMMENT 'SUBMITTED/APPROVED/REJECTED/SETTLED',
  remark              VARCHAR(500) NULL,
  created_at          DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at          DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_report_no (report_no),
  KEY idx_report_emp_month (employee_id, report_month, status),
  KEY idx_report_order (work_order_id),
  KEY idx_report_wop (work_order_process_id),
  CONSTRAINT fk_report_order FOREIGN KEY (work_order_id) REFERENCES mes_work_order (id),
  CONSTRAINT fk_report_wop FOREIGN KEY (work_order_process_id) REFERENCES mes_work_order_process (id),
  CONSTRAINT fk_report_emp FOREIGN KEY (employee_id) REFERENCES mes_employee (id),
  CONSTRAINT fk_report_process FOREIGN KEY (process_id) REFERENCES mes_process (id),
  CONSTRAINT ck_report_qty CHECK (qualified_qty >= 0 AND defect_qty >= 0),
  CONSTRAINT ck_report_qc CHECK (quality_coefficient BETWEEN 0.80 AND 1.00)
) ENGINE=InnoDB COMMENT='报工明细表';

-- 9.1 报工月分表示例
CREATE TABLE mes_work_report_202611 LIKE mes_work_report;
ALTER TABLE mes_work_report_202611 COMMENT='报工明细月分表 2026-11';

-- -------------------------------------------------------------
-- 10. 计件工资明细
-- -------------------------------------------------------------
CREATE TABLE mes_wage_detail (
  id                  BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  wage_no             VARCHAR(40) NOT NULL,
  employee_id         BIGINT UNSIGNED NOT NULL,
  work_report_id      BIGINT UNSIGNED NOT NULL,
  work_order_id       BIGINT UNSIGNED NOT NULL,
  process_id          BIGINT UNSIGNED NOT NULL,
  wage_month          CHAR(7) NOT NULL COMMENT '工资月份 YYYY-MM',
  qualified_qty       INT UNSIGNED NOT NULL,
  unit_price          DECIMAL(10,4) NOT NULL,
  quality_coefficient DECIMAL(5,4) NOT NULL,
  skill_coefficient   DECIMAL(5,4) NOT NULL,
  base_amount         DECIMAL(12,2) NOT NULL COMMENT '合格数×单价×质量系数',
  adjustment_amount   DECIMAL(12,2) NOT NULL DEFAULT 0 COMMENT '奖罚调整',
  payable_amount      DECIMAL(12,2) NOT NULL COMMENT 'base×技能系数+调整',
  status              VARCHAR(20) NOT NULL DEFAULT 'CALCULATED' COMMENT 'CALCULATED/CONFIRMED/PAID/VOID',
  calc_at             DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  created_at          DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at          DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_wage_no (wage_no),
  UNIQUE KEY uk_wage_emp_report (employee_id, work_report_id) COMMENT '幂等：一名员工同一报工只结算一次',
  KEY idx_wage_emp_month (employee_id, wage_month),
  KEY idx_wage_month_status (wage_month, status),
  CONSTRAINT fk_wage_emp FOREIGN KEY (employee_id) REFERENCES mes_employee (id),
  CONSTRAINT fk_wage_report FOREIGN KEY (work_report_id) REFERENCES mes_work_report (id),
  CONSTRAINT fk_wage_order FOREIGN KEY (work_order_id) REFERENCES mes_work_order (id),
  CONSTRAINT fk_wage_process FOREIGN KEY (process_id) REFERENCES mes_process (id)
) ENGINE=InnoDB COMMENT='计件工资明细';

-- -------------------------------------------------------------
-- 11. 权限与安全（RBAC + 数据范围 + 登录审计）
-- -------------------------------------------------------------
CREATE TABLE sys_user (
  id              BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  username        VARCHAR(64) NOT NULL,
  password_hash   VARCHAR(100) NOT NULL COMMENT 'BCrypt/Argon2id 哈希',
  employee_id     BIGINT UNSIGNED NULL COMMENT '关联员工，操作工/班组长必填',
  display_name    VARCHAR(64) NOT NULL,
  status          TINYINT NOT NULL DEFAULT 1 COMMENT '1启用 0禁用 2锁定',
  failed_attempts TINYINT UNSIGNED NOT NULL DEFAULT 0,
  locked_until    DATETIME(3) NULL,
  mfa_secret      VARCHAR(128) NULL COMMENT 'TOTP 密钥密文',
  last_login_at   DATETIME(3) NULL,
  pwd_updated_at  DATETIME(3) NULL,
  created_at      DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  updated_at      DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username),
  UNIQUE KEY uk_user_emp (employee_id),
  CONSTRAINT fk_user_emp FOREIGN KEY (employee_id) REFERENCES mes_employee (id)
) ENGINE=InnoDB COMMENT='系统用户';

CREATE TABLE sys_role (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  role_code   VARCHAR(40) NOT NULL,
  role_name   VARCHAR(64) NOT NULL,
  description VARCHAR(255) NULL,
  built_in    TINYINT NOT NULL DEFAULT 0,
  status      TINYINT NOT NULL DEFAULT 1,
  created_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_code (role_code)
) ENGINE=InnoDB COMMENT='角色';

CREATE TABLE sys_permission (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  perm_code   VARCHAR(80) NOT NULL COMMENT '如 wage:calculate',
  perm_name   VARCHAR(80) NOT NULL,
  perm_type   VARCHAR(16) NOT NULL COMMENT 'MENU/BUTTON/API/DATA',
  resource    VARCHAR(160) NULL COMMENT 'HTTP方法+路径或前端路由',
  action      VARCHAR(16) NULL COMMENT 'READ/CREATE/UPDATE/DELETE/EXECUTE',
  parent_id   BIGINT UNSIGNED NULL,
  status      TINYINT NOT NULL DEFAULT 1,
  created_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_perm_code (perm_code),
  KEY idx_perm_parent (parent_id)
) ENGINE=InnoDB COMMENT='功能权限点';

CREATE TABLE sys_user_role (
  user_id BIGINT UNSIGNED NOT NULL,
  role_id BIGINT UNSIGNED NOT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (user_id, role_id),
  CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE,
  CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='用户-角色';

CREATE TABLE sys_role_permission (
  role_id BIGINT UNSIGNED NOT NULL,
  perm_id BIGINT UNSIGNED NOT NULL,
  created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (role_id, perm_id),
  CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE,
  CONSTRAINT fk_rp_perm FOREIGN KEY (perm_id) REFERENCES sys_permission (id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='角色-权限';

CREATE TABLE sys_role_data_scope (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  role_id     BIGINT UNSIGNED NOT NULL,
  scope_type  VARCHAR(16) NOT NULL COMMENT 'ALL/WORKSHOP/TEAM/SELF',
  scope_value VARCHAR(64) NULL COMMENT '车间编码或班组ID，ALL/SELF 可为空',
  created_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_role_scope (role_id, scope_type, scope_value),
  CONSTRAINT fk_scope_role FOREIGN KEY (role_id) REFERENCES sys_role (id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='角色数据范围';

CREATE TABLE sys_login_log (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  username    VARCHAR(64) NOT NULL,
  ip          VARCHAR(45) NULL,
  user_agent  VARCHAR(255) NULL,
  result      VARCHAR(16) NOT NULL COMMENT 'SUCCESS/FAIL/LOCKED',
  fail_reason VARCHAR(120) NULL,
  login_at    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  KEY idx_login_username_time (username, login_at),
  KEY idx_login_ip_time (ip, login_at)
) ENGINE=InnoDB COMMENT='登录审计日志';

CREATE TABLE sys_refresh_token (
  id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT,
  user_id     BIGINT UNSIGNED NOT NULL,
  token_hash  CHAR(64) NOT NULL COMMENT 'SHA-256(token)',
  expires_at  DATETIME(3) NOT NULL,
  revoked     TINYINT NOT NULL DEFAULT 0,
  device_info VARCHAR(120) NULL,
  created_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  PRIMARY KEY (id),
  UNIQUE KEY uk_token_hash (token_hash),
  KEY idx_rt_user (user_id),
  CONSTRAINT fk_rt_user FOREIGN KEY (user_id) REFERENCES sys_user (id) ON DELETE CASCADE
) ENGINE=InnoDB COMMENT='刷新令牌（可撤销）';

SET FOREIGN_KEY_CHECKS = 1;

-- 为演示方便，建立独立应用账号（生产环境应只授予所需库权限）
CREATE USER IF NOT EXISTS 'mes_app'@'localhost' IDENTIFIED BY 'Mes@2026!';
CREATE USER IF NOT EXISTS 'mes_app'@'127.0.0.1' IDENTIFIED BY 'Mes@2026!';
GRANT SELECT, INSERT, UPDATE, DELETE ON bag_mes.* TO 'mes_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON bag_mes.* TO 'mes_app'@'127.0.0.1';
FLUSH PRIVILEGES;

