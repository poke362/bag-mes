USE bag_mes_sched;
SET NAMES utf8mb4;

INSERT INTO mes_process (id, process_code, process_name, capability_code, standard_minutes) VALUES
(1,'CUT','裁断开料','CUT',2.00),
(2,'SEW','缝制','SEW',5.00),
(3,'ASM','五金装配','ASM',3.00),
(4,'QC','成品质检','QC',1.00);

INSERT INTO mes_production_line (id, line_code, line_name, capability_code, capacity_per_hour, status) VALUES
(1,'L-CUT-01','裁断一线','CUT',20,1),
(2,'L-SEW-01','缝制一线','SEW',8,1),
(3,'L-SEW-02','缝制二线','SEW',8,1),
(4,'L-ASM-01','装配一线','ASM',15,1),
(5,'L-QC-01','质检包装线','QC',40,1);

INSERT INTO mes_work_order (id, order_no, product_name, quantity, priority, due_date, status) VALUES
(1,'WO2026112001','1680D 商务双肩包',60,1,'2026-11-22 18:00:00','RELEASED'),
(2,'WO2026112002','轻量登机旅行箱',40,2,'2026-11-24 18:00:00','RELEASED'),
(3,'WO2026112003','女士通勤手提包',80,2,'2026-11-26 18:00:00','RELEASED'),
(4,'WO2026112004','儿童护脊书包',30,3,'2026-11-27 18:00:00','RELEASED'),
(5,'WO2026112005','加急腰包',60,1,'2026-11-21 18:00:00','RELEASED');

INSERT INTO mes_work_order_process (work_order_id, process_id, seq_no, plan_qty, status)
SELECT 1, id, seq, 60, 'PENDING' FROM (
  SELECT 1 id, 10 seq UNION ALL SELECT 2,20 UNION ALL SELECT 3,30 UNION ALL SELECT 4,40
) t;
INSERT INTO mes_work_order_process (work_order_id, process_id, seq_no, plan_qty, status)
SELECT 2, id, seq, 40, 'PENDING' FROM (
  SELECT 1 id, 10 seq UNION ALL SELECT 2,20 UNION ALL SELECT 3,30 UNION ALL SELECT 4,40
) t;
INSERT INTO mes_work_order_process (work_order_id, process_id, seq_no, plan_qty, status)
SELECT 3, id, seq, 80, 'PENDING' FROM (
  SELECT 1 id, 10 seq UNION ALL SELECT 2,20 UNION ALL SELECT 3,30 UNION ALL SELECT 4,40
) t;
INSERT INTO mes_work_order_process (work_order_id, process_id, seq_no, plan_qty, status)
SELECT 4, id, seq, 30, 'PENDING' FROM (
  SELECT 1 id, 10 seq UNION ALL SELECT 2,20 UNION ALL SELECT 3,30 UNION ALL SELECT 4,40
) t;
INSERT INTO mes_work_order_process (work_order_id, process_id, seq_no, plan_qty, status)
SELECT 5, id, seq, 60, 'PENDING' FROM (
  SELECT 1 id, 10 seq UNION ALL SELECT 2,20 UNION ALL SELECT 3,30 UNION ALL SELECT 4,40
) t;

-- 2026-11-20 至 11-27，每条产线每天一个白班 08:00-17:00
INSERT INTO mes_shift (line_id, shift_date, start_time, end_time, capacity_minutes)
SELECT l.id, d.d, TIMESTAMP(d.d, '08:00:00'), TIMESTAMP(d.d, '17:00:00'), 540
FROM mes_production_line l
JOIN (SELECT DATE('2026-11-20') d UNION ALL SELECT DATE('2026-11-21') UNION ALL
      SELECT DATE('2026-11-22') UNION ALL SELECT DATE('2026-11-23') UNION ALL
      SELECT DATE('2026-11-24') UNION ALL SELECT DATE('2026-11-25') UNION ALL
      SELECT DATE('2026-11-26') UNION ALL SELECT DATE('2026-11-27')) d
WHERE l.status = 1;
