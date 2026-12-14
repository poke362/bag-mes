# 箱包企业制造执行系统（MES）· JavaEE 期末项目源码

## 1. 项目说明

本项目是《Java EE 框架应用开发》期末小组项目，围绕箱包企业“排产—报工—薪资”业务闭环实现两个 Spring Boot 服务：

- `schedule-service`：工单、工序、产线、班次、排产任务与排产结果，核心策略为 `HYBRID_EDD`（优先级 + EDD + 有限产能贪心）。
- `wage-service`：读取已审核报工，按计件规则核算工资，支持个人查询、月度汇总和明细查询。

成员：刘博文（202410098123，组长，65%）、袁志羽（35%）。
指导教师：王方丽。

## 2. 目录结构

```text
bag-mes/
├─ README.md
├─ sql/                         # bag_mes 库：22 张表 + 种子数据 + 验收 SQL
│  ├─ 01_schema.sql
│  ├─ 02_seed.sql
│  └─ 03_verify.sql
├─ evidence/                    # 工资接口原始响应、数据库核验、测试日志
├─ schedule-service/
│  ├─ pom.xml
│  ├─ README.md
│  ├─ sql/                      # bag_mes_sched 库：排产 9 张表 + 种子数据
│  ├─ evidence/                 # 排产接口原始响应、结果表
│  └─ src/main/java/com/bagmes/schedule/
│     ├─ controller/            # WorkOrderController、ScheduleController
│     ├─ service/               # ScheduleService、SchedulingEngine
│     ├─ mapper/                # Mapper 接口 + JdbcTemplate 实现
│     ├─ entity/ dto/ common/
│     └─ ScheduleApplication.java
└─ wage-service/
   ├─ pom.xml
   ├─ run.ps1
   └─ src/main/java/com/bagmes/wage/
      ├─ controller/            # WageController
      ├─ service/               # WageService、WageCalculator、WageNoGenerator
      ├─ dao/                   # EmployeeDao、WorkReportDao、WageDao
      ├─ entity/ dto/ common/
      └─ BagMesWageApplication.java
```

## 3. 运行环境

- JDK 21.0.6
- Maven 3.9.9
- Spring Boot 3.3.5
- MySQL 9.7（InnoDB，utf8mb4）
- 端口：schedule-service `8082`，wage-service `8080`，MySQL `3307`

## 4. 数据库初始化

```bash
# 排产库 bag_mes_sched
mysql -h127.0.0.1 -P3307 -uroot < schedule-service/sql/01_schema.sql
mysql -h127.0.0.1 -P3307 -uroot < schedule-service/sql/02_seed.sql

# 工资/报工库 bag_mes
mysql -h127.0.0.1 -P3307 -uroot < sql/01_schema.sql
mysql -h127.0.0.1 -P3307 -uroot < sql/02_seed.sql
```

两个服务的数据源账号见各自 `src/main/resources/application.yml`，如本机密码不同请先修改。

## 5. 构建与启动

```bash
cd schedule-service
mvn test
mvn package -DskipTests
java -jar target/bag-mes-schedule-service.jar

cd ../wage-service
mvn test
mvn package -DskipTests
java -jar target/bag-mes-wage-service.jar
```

Windows 下工资服务也可直接运行 `wage-service/run.ps1`。

## 6. 核心接口

排产服务：

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/v1/work-orders` | 工单列表 |
| POST | `/api/v1/schedule/tasks` | 创建排产任务 |
| GET | `/api/v1/schedule/tasks` | 任务列表 |
| GET | `/api/v1/schedule/tasks/{id}` | 任务详情 |
| POST | `/api/v1/schedule/tasks/{id}/run` | 执行排产 |
| GET | `/api/v1/schedule/tasks/{id}/result` | 查询排产结果 |

工资服务：

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/api/v1/wages/calculate` | 核算某员工某月工资 |
| GET | `/api/v1/wages?employeeId=1&wageMonth=2026-11` | 个人工资汇总与明细 |
| GET | `/api/v1/wages/summary?wageMonth=2026-11` | 月度全员汇总 |
| GET | `/api/v1/wages/detail/{id}` | 单条工资明细 |

## 7. 数据闭环

```text
mes_schedule_detail（排产明细）
        ↓ 按工序执行
mes_work_report（报工，SUBMITTED → APPROVED）
        ↓ 工资核算只读 APPROVED
mes_wage_detail（工资明细）
```

工资计算口径：

```text
计件基数 = ROUND(合格数量 × 单价快照 × 质量系数, 2)
应付金额 = ROUND(计件基数 × 技能系数 + 调整金额, 2)
合计     = Σ 每条工资明细
```

## 8. 实测数据

- 排产：5 张工单、20 道工序、0 冲突、跨度 4695 min、平均利用率 12.65%。
- 工资：4 名员工、10 条报工、10 条工资明细，合计 4,769.00 元；张伟 3 条明细、2,080.51 元。
- 接口：排产 176 ms → 118 ms；单任务 SQL 26 次 → 4 次。
- 测试：`mvn test` 通过；接口响应和数据库核验见 `evidence/`。

## 9. 说明

- 持久层使用 Spring JDBC（JdbcTemplate）参数化 SQL，未使用 MyBatis/JPA；如课程要求 ORM，可在答辩中说明该取舍。
- 报工数据表、状态字段和工资读取逻辑已包含在 `sql/01_schema.sql` 与 `wage-service` 中；独立报工 Controller 如未包含，请按项目文档 3.5/3.7 的接口契约补充或使用现有报工数据演示。
- 前端页面、物料/质检模块、Spring Security 权限认证未纳入本次必做范围。
