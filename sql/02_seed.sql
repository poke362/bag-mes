-- =============================================================
-- 箱包 MES 演示数据（2026-11）
-- =============================================================
USE bag_mes;
SET NAMES utf8mb4;

-- 班组
INSERT INTO mes_team (id, team_code, team_name, workshop, leader_emp_id, status) VALUES
(1,'T01','裁断组','一号车间',3,1),
(2,'T02','缝制一组','一号车间',1,1),
(3,'T03','装配组','二号车间',NULL,1),
(4,'T04','质检包装组','二号车间',4,1);

-- 员工
INSERT INTO mes_employee (id, emp_no, emp_name, team_id, skill_level, skill_coefficient, entry_date, status) VALUES
(1,'E2023001','张伟',2,'P4',1.0800,'2023-03-06',1),
(2,'E2023002','李娜',2,'P3',1.0300,'2023-07-18',1),
(3,'E2024003','王强',1,'P2',1.0000,'2024-02-26',1),
(4,'E2024004','陈静',4,'P3',1.0000,'2024-05-09',1),
(5,'E2025005','赵磊',3,'P2',1.0000,'2025-01-13',1);

-- 工序
INSERT INTO mes_process (id, process_code, process_name, process_type, standard_minutes, unit_price, quality_standard, status) VALUES
(1,'CUT-01','裁断开料','CUTTING',4.50,3.5000,'刀口平直，尺寸误差≤2mm',1),
(2,'EDGE-01','边缘处理','EDGE',3.20,2.2000,'油边均匀，无溢胶',1),
(3,'SEW-01','缝制','SEWING',12.00,8.5000,'针距3.0±0.2mm，无跳线',1),
(4,'ASM-01','五金装配','ASSEMBLY',8.00,5.6000,'铆钉牢固，开合顺畅',1),
(5,'QC-01','成品质检','QC',2.50,1.5000,'按AQL 2.5抽检',1),
(6,'PACK-01','包装入库','PACKING',2.00,1.2000,'无划伤，标签准确',1);

-- 工单
INSERT INTO mes_work_order
(id, order_no, order_month, product_code, product_name, plan_qty, completed_qty, defect_qty, priority, status,
 team_id, plan_start_date, plan_end_date, actual_start_at, version, created_by) VALUES
(1,'WO202611001','202611','BAG-BP-1680','1680D 商务双肩包',500,320,8,1,'IN_PROGRESS',2,'2026-11-01','2026-11-20','2026-11-01 08:10:00',3,2),
(2,'WO202611002','202611','BAG-TR-210','轻量登机旅行箱',300,150,3,2,'IN_PROGRESS',3,'2026-11-03','2026-11-22','2026-11-03 08:30:00',2,2),
(3,'WO202611003','202611','BAG-LD-075','女士通勤手提包',800,200,12,2,'IN_PROGRESS',2,'2026-11-05','2026-11-28','2026-11-05 08:00:00',1,2),
(4,'WO202611004','202611','BAG-KD-032','儿童护脊书包',600,180,5,3,'RELEASED',1,'2026-11-10','2026-12-05',NULL,0,2);

INSERT INTO mes_work_order_ext
(work_order_id, customer_name, sales_order_no, style_no, color, tech_requirements, attachment_json, special_note) VALUES
(1,'杭州云途户外用品有限公司','SO-2026-1108','BP-1680','曜石黑','1680D牛津布，YKK拉链，肩带加宽减压，背部透气网布','{"drawing":"BP-1680-v3.pdf","colors":["black","gray"]}','首批300件需随货提供质检报告'),
(2,'宁波远行箱包贸易有限公司','SO-2026-1112','TR-210','雾霾蓝','ABS+PC复合箱体，静音万向轮，TSA海关锁','{"drawing":"TR-210-v2.pdf"}','外箱印刷客户LOGO'),
(3,'上海知雅服饰有限公司','SO-2026-1115','LD-075','焦糖棕','头层牛皮，手工油边，磁吸开合','{"drawing":"LD-075-v1.pdf"}','每件独立防尘袋'),
(4,'南京小树苗文具有限公司','SO-2026-1120','KD-032','森林绿','轻量护脊，反光条，A4课本容量','{"drawing":"KD-032-v4.pdf"}','开学季订单，交期不可延');

INSERT INTO mes_work_order_stat (work_order_id, reported_qty, inspected_qty, issued_material_cnt, last_report_at) VALUES
(1,320,312,2,'2026-11-08 17:20:00'),
(2,150,148,1,'2026-11-09 16:40:00'),
(3,200,196,1,'2026-11-12 17:10:00'),
(4,180,178,1,'2026-11-15 16:50:00');

-- 工单工序
INSERT INTO mes_work_order_process
(id, work_order_id, process_id, seq_no, plan_qty, completed_qty, unit_price_snapshot, assigned_employee_id, status, start_at, version) VALUES
(1,1,1,10,500,320,3.5000,1,'IN_PROGRESS','2026-11-01 08:10:00',2),
(2,1,2,20,500,300,2.2000,4,'IN_PROGRESS','2026-11-02 08:00:00',1),
(3,1,3,30,500,260,8.5000,2,'IN_PROGRESS','2026-11-02 08:30:00',2),
(4,2,4,40,300,150,5.6000,1,'IN_PROGRESS','2026-11-03 08:30:00',1),
(5,3,3,30,800,200,8.5000,2,'IN_PROGRESS','2026-11-05 08:00:00',1),
(6,3,6,60,800,160,1.2000,3,'IN_PROGRESS','2026-11-06 09:00:00',1),
(7,4,1,10,600,200,3.5000,3,'IN_PROGRESS','2026-11-10 08:00:00',1),
(8,4,6,60,600,180,1.2000,4,'IN_PROGRESS','2026-11-10 09:00:00',1);

-- 物料与库存
INSERT INTO mes_material (id, material_code, material_name, category, spec, unit, unit_cost, safety_stock, status) VALUES
(1,'M-FAB-001','1680D牛津布','面料','1680D/PU涂层 1.5m幅宽','米',28.5000,800,1),
(2,'M-FAB-002','210D涤纶里布','面料','210D/210T 1.5m幅宽','米',9.8000,1200,1),
(3,'M-ZIP-001','5号树脂拉链','拉链','5# 双头 80cm','条',2.4000,3000,1),
(4,'M-HW-001','合金肩带扣','五金','38mm 枪色','个',3.6000,2000,1),
(5,'M-PKG-001','五层瓦楞纸箱','包装','60×45×30cm','个',6.8000,500,1),
(6,'M-PKG-002','无纺布防尘袋','包装','40×50cm','个',1.2000,1000,1);

INSERT INTO mes_inventory (id, material_id, warehouse_code, batch_no, available_qty, locked_qty, version) VALUES
(1,1,'WH-RM-01','FAB20261020',4200.000,600.000,3),
(2,2,'WH-RM-01','LIN20261018',6800.000,400.000,2),
(3,3,'WH-RM-02','ZIP20261025',9800.000,1200.000,5),
(4,4,'WH-RM-02','HW20261022',3500.000,500.000,2),
(5,5,'WH-FG-01','BOX20261101',1800.000,300.000,1),
(6,6,'WH-FG-01','BAG20261102',2600.000,200.000,1);

INSERT INTO mes_material_issue
(id, issue_no, work_order_id, material_id, warehouse_code, batch_no, issue_qty, issued_by, issued_at, status, remark) VALUES
(1,'MI20261101001',1,1,'WH-RM-01','FAB20261020',620.000,6,'2026-11-01 08:00:00','ISSUED','双肩包首批面料'),
(2,'MI20261101002',1,3,'WH-RM-02','ZIP20261025',520.000,6,'2026-11-01 08:05:00','ISSUED','主袋+前袋拉链'),
(3,'MI20261103001',2,4,'WH-RM-02','HW20261022',320.000,6,'2026-11-03 08:10:00','ISSUED','箱体五金件'),
(4,'MI20261105001',3,6,'WH-FG-01','BAG20261102',220.000,6,'2026-11-05 07:50:00','ISSUED','独立防尘袋');

-- 报工明细（10条，覆盖4名员工；金额=合格数×单价×质量系数）
INSERT INTO mes_work_report
(id, report_no, work_order_id, work_order_process_id, employee_id, process_id, report_date, report_month,
 qualified_qty, defect_qty, unit_price_snapshot, quality_coefficient, work_hours, wage_amount, status, remark) VALUES
(1,'WR20261103001',1,1,1,1,'2026-11-03','2026-11',120,2,3.5000,1.0000,7.50,420.00,'APPROVED','裁断首件确认合格'),
(2,'WR20261105001',1,3,1,3,'2026-11-05','2026-11',80,4,8.5000,0.9800,9.00,666.40,'APPROVED','针距抽检合格'),
(3,'WR20261108001',2,4,1,4,'2026-11-08','2026-11',150,0,5.6000,1.0000,8.00,840.00,'APPROVED','五金装配全部合格'),
(4,'WR20261106001',1,3,2,3,'2026-11-06','2026-11',60,2,8.5000,0.9800,7.00,499.80,'APPROVED',''),
(5,'WR20261110001',4,8,2,6,'2026-11-10','2026-11',200,0,1.2000,1.0000,6.50,240.00,'APPROVED','包装抽检通过'),
(6,'WR20261112001',3,6,2,6,'2026-11-12','2026-11',100,0,1.5000,1.0000,4.00,150.00,'APPROVED','成品质检合格'),
(7,'WR20261107001',1,1,3,1,'2026-11-07','2026-11',200,0,3.5000,1.0000,8.00,700.00,'APPROVED',''),
(8,'WR20261109001',2,4,3,4,'2026-11-09','2026-11',100,5,5.6000,0.9500,7.50,532.00,'APPROVED','5件铆钉松动已返修'),
(9,'WR20261111001',1,2,4,2,'2026-11-11','2026-11',180,0,2.2000,1.0000,8.50,396.00,'APPROVED',''),
(10,'WR20261115001',4,8,4,6,'2026-11-15','2026-11',120,0,1.2000,1.0000,5.00,144.00,'APPROVED','');

-- 权限种子
INSERT INTO sys_role (id, role_code, role_name, description, built_in) VALUES
(1,'SYS_ADMIN','系统管理员','系统配置、用户与权限管理',1),
(2,'PROD_MANAGER','生产经理','全厂生产计划、工单与工资审批',1),
(3,'WORKSHOP_LEADER','车间主管','本车间工单、排产、报工审核',0),
(4,'TEAM_LEADER','班组长','本班组派工、报工与进度查看',0),
(5,'OPERATOR','操作工','本人报工与工资查询',0),
(6,'QC','质检员','质检、返工判定',0),
(7,'WAREHOUSE','仓库员','领料、出入库',0),
(8,'PAYROLL','工资员','工资核算、复核与发放',0);

INSERT INTO sys_permission (id, perm_code, perm_name, perm_type, resource, action) VALUES
(1,'workorder:view','查看工单','MENU','/mes/work-orders','READ'),
(2,'workorder:create','新建工单','BUTTON','POST /api/v1/work-orders','CREATE'),
(3,'workorder:release','下达工单','BUTTON','POST /api/v1/work-orders/{id}/release','UPDATE'),
(4,'workorder:close','关闭工单','BUTTON','POST /api/v1/work-orders/{id}/close','UPDATE'),
(5,'schedule:execute','批量排产','BUTTON','POST /api/v1/schedules','EXECUTE'),
(6,'report:submit','提交报工','BUTTON','POST /api/v1/work-reports','CREATE'),
(7,'report:approve','审核报工','BUTTON','POST /api/v1/work-reports/{id}/approve','UPDATE'),
(8,'material:issue','领料出库','BUTTON','POST /api/v1/material-issues','CREATE'),
(9,'quality:inspect','质检判定','BUTTON','POST /api/v1/inspections','CREATE'),
(10,'wage:calculate','核算工资','BUTTON','POST /api/v1/wages/calculate','EXECUTE'),
(11,'wage:query','查询工资','API','GET /api/v1/wages','READ'),
(12,'wage:confirm','确认工资','BUTTON','POST /api/v1/wages/confirm','UPDATE'),
(13,'wage:pay','工资发放','BUTTON','POST /api/v1/wages/pay','UPDATE'),
(14,'system:user','用户管理','MENU','/system/users','READ'),
(15,'system:role','角色管理','MENU','/system/roles','READ'),
(16,'system:audit','审计日志','MENU','/system/login-logs','READ'),
(17,'dashboard:view','生产看板','MENU','/dashboard','READ');

INSERT INTO sys_user (id, username, password_hash, employee_id, display_name, status, pwd_updated_at) VALUES
(1,'admin','$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',NULL,'系统管理员',1,'2026-10-01 09:00:00'),
(2,'manager','$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',NULL,'周敏（生产经理）',1,'2026-10-01 09:00:00'),
(3,'leader01','$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',1,'张伟（缝制一组）',1,'2026-10-01 09:00:00'),
(4,'worker02','$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',2,'李娜',1,'2026-10-01 09:00:00'),
(5,'qc01','$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',4,'陈静（质检）',1,'2026-10-01 09:00:00'),
(6,'warehouse01','$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',NULL,'刘洋（仓库）',1,'2026-10-01 09:00:00'),
(7,'payroll01','$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy',NULL,'孙倩（工资员）',1,'2026-10-01 09:00:00');

INSERT INTO sys_user_role (user_id, role_id) VALUES
(1,1),(2,2),(3,4),(4,5),(5,6),(6,7),(7,8);

INSERT INTO sys_role_permission (role_id, perm_id) VALUES
(1,1),(1,2),(1,3),(1,4),(1,5),(1,6),(1,7),(1,8),(1,9),(1,10),(1,11),(1,12),(1,13),(1,14),(1,15),(1,16),(1,17),
(2,1),(2,2),(2,3),(2,4),(2,5),(2,7),(2,10),(2,11),(2,12),(2,17),
(3,1),(3,3),(3,4),(3,5),(3,7),(3,11),(3,17),
(4,1),(4,6),(4,7),(4,11),(4,17),
(5,6),(5,11),
(6,1),(6,9),(6,17),
(7,1),(7,8),
(8,10),(8,11),(8,12),(8,13);

INSERT INTO sys_role_data_scope (role_id, scope_type, scope_value) VALUES
(1,'ALL',NULL),
(2,'ALL',NULL),
(3,'WORKSHOP','WS-01'),
(4,'TEAM','2'),
(5,'SELF',NULL),
(6,'WORKSHOP','WS-02'),
(7,'ALL',NULL),
(8,'ALL',NULL);

-- 系统字典：数据范围说明
INSERT INTO sys_login_log (username, ip, user_agent, result, fail_reason, login_at) VALUES
('admin','127.0.0.1','Mozilla/5.0 (Windows NT 10.0; Win64; x64)','SUCCESS',NULL,'2026-11-17 08:30:12'),
('worker02','127.0.0.1','Mozilla/5.0 (Windows NT 10.0; Win64; x64)','SUCCESS',NULL,'2026-11-17 08:45:03'),
('unknown','10.10.8.23','curl/8.9.1','FAIL','用户名或密码错误','2026-11-17 09:02:41'),
('worker02','10.10.8.23','python-requests/2.32','LOCKED','连续失败5次，账户锁定30分钟','2026-11-17 09:03:10');

