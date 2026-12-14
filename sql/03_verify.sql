-- =============================================================
-- 箱包 MES 数据库验收查询
-- =============================================================
USE bag_mes;
SET NAMES utf8mb4;

-- 1. 表数量：12 张业务表 + 8 张安全表 + 2 张月分表示例 = 22
SELECT COUNT(*) AS table_count
FROM information_schema.tables
WHERE table_schema = 'bag_mes';

-- 2. 报工与工资条数：应为 10 / 10
SELECT (SELECT COUNT(*) FROM mes_work_report) AS report_rows,
       (SELECT COUNT(*) FROM mes_wage_detail) AS wage_rows;

-- 3. 未被工资明细覆盖的已审核报工：应为 0
SELECT COUNT(*) AS unsettled_approved
FROM mes_work_report r
WHERE r.status = 'APPROVED'
  AND NOT EXISTS (SELECT 1 FROM mes_wage_detail w WHERE w.work_report_id = r.id);

-- 4. 2026-11 工资汇总：应为 10 条 / 4769.00
SELECT COUNT(*) AS detail_count, SUM(payable_amount) AS total_payable
FROM mes_wage_detail
WHERE wage_month = '2026-11' AND status <> 'VOID';

-- 5. 每个员工的工资条数及金额
SELECT w.employee_id, e.emp_name, COUNT(*) AS detail_count,
       SUM(w.payable_amount) AS total_payable
FROM mes_wage_detail w
JOIN mes_employee e ON e.id = w.employee_id
WHERE w.wage_month = '2026-11'
GROUP BY w.employee_id, e.emp_name
ORDER BY w.employee_id;

-- 6. 重复结算检查：应为 0 行
SELECT employee_id, work_report_id, COUNT(*) AS cnt
FROM mes_wage_detail
GROUP BY employee_id, work_report_id
HAVING COUNT(*) > 1;

-- 7. 工单分片键完整性：order_month 必须为 6 位数字
SELECT COUNT(*) AS invalid_order_month
FROM mes_work_order
WHERE order_month NOT REGEXP '^[0-9]{6}$';
