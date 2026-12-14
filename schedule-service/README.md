# 实验二 · MES 智能排产模块

本目录是 JavaEE 上机实验二的配套工程，对应报告模板“实验二 MES系统模块开发与代码调试优化”。

## 运行环境

- JDK 21.0.6
- Maven 3.9.9
- Spring Boot 3.3.5
- MySQL 9.7
- 数据库：`bag_mes_sched`
- 应用端口：`8082`

## 初始化数据库

```bash
mysql -h127.0.0.1 -P3307 -uroot < sql/01_schema.sql
mysql -h127.0.0.1 -P3307 -uroot < sql/02_seed.sql
```

数据库账号：`sched_app / Sched@2026!`。如使用本机其他 MySQL，请修改 `src/main/resources/application.yml`。

## 构建与启动

```bash
mvn test
mvn package -DskipTests
java -jar target/bag-mes-schedule-service.jar
```

## 接口

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/api/v1/work-orders` | 工单列表 |
| GET | `/api/v1/work-orders/{id}` | 工单及工序 |
| POST | `/api/v1/work-orders` | 创建工单，自动生成 4 道标准工序 |
| GET | `/api/v1/lines` | 可用产线 |
| POST | `/api/v1/schedule/tasks` | 创建排产任务（策略类型 + 参数） |
| POST | `/api/v1/schedule/tasks/{id}/run` | 执行排产，生成结果主表与明细 |
| GET | `/api/v1/schedule/tasks/{id}/result` | 查询排产结果 |

创建任务示例：

```bash
curl -X POST http://127.0.0.1:8082/api/v1/schedule/tasks \
  -H "Content-Type: application/json" \
  -d '{
    "taskName": "2026-11-20 箱包周计划",
    "strategyType": "HYBRID_EDD",
    "orderIds": [1,2,3,4,5],
    "params": {
      "priorityWeight": "0.6",
      "dueDateWeight": "0.4",
      "setupPenaltyMinutes": "15",
      "allowOvertime": "false"
    }
  }'
```

执行：

```bash
curl -X POST http://127.0.0.1:8082/api/v1/schedule/tasks/1/run
```

## 策略与实测

- 策略：优先级 + EDD + 有限产能贪心；按 `priority`、`due_date` 排序，在具备对应 `capability_code` 的产线中选择班次内最早可完成的窗口；换单加 `setupPenaltyMinutes`。
- 数据：5 张工单、20 道工序、5 条产线、40 个班次。
- 结果：5 单全部排产，20 条明细，跨度 4 695 分钟，冲突 0，平均利用率 12.65%。
- 异常：重复执行返回 409（40910），非法工单返回 400（40010），非法策略返回 400（40001）。
- 单元测试：2 个，`Tests run: 2, Failures: 0, Errors: 0`。

## 目录

```
schedule-service/
├─ sql/01_schema.sql       # 9 张排产表
├─ sql/02_seed.sql         # 5 工单、20 工序、40 班次
├─ src/main/java/com/bagmes/schedule/
│  ├─ controller/          # WorkOrderController、ScheduleController
│  ├─ service/             # ScheduleService、ScheduleServiceImpl、SchedulingEngine
│  ├─ mapper/              # 4 个 Mapper 接口与 JDBC 实现
│  ├─ entity/ dto/ common/
│  └─ ScheduleApplication.java
├─ src/test/java/...       # SchedulingEngineTest
└─ docs/assets/            # 报告用 E-R、代码、API、数据库截图
```
