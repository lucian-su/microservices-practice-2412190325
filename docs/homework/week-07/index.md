# Week 07：服务注册与发现

姓名：施晨煜；学号：2412190325；项目：桌游社活动管理与组队平台。

## 1. 部署 Nacos 并注册三个业务服务

本周在 Week 06 的三个业务服务基础上接入 Nacos 3.2.4，保留 `monolith/`、原有服务接口、数据库归属和业务规则。

| 服务名 | 宿主机端口 | 数据库 | Nacos 分组 |
|---|---:|---|---|
| `member-service` | 8091 | `members_db` | `BOARDGAME_GROUP` |
| `activity-service` | 8092 | `activities_db` | `BOARDGAME_GROUP` |
| `registration-service` | 8093 | `registrations_db` | `BOARDGAME_GROUP` |

Nacos 使用单机模式和持久化数据卷 `nacos-data`。控制台映射 `18080:8080`，HTTP 服务端口为 `8848`，SDK gRPC 端口为 `9848`。容器内业务服务通过 `nacos:8848` 连接注册中心。端口仅绑定本机回环地址，不向公网暴露。

首次初始化前执行：

```bash
# 若 Week06 容器仍在运行，先停止旧编排并保留数据库卷
docker compose -f compose.week06.yaml down
bash scripts/week07/setup-env.sh
docker compose config --quiet
docker compose up -d nacos
```

打开 `http://localhost:18080/`，使用用户名 `nacos` 初始化管理员密码，密码使用本地 `.env` 中的 `NACOS_PASSWORD`。等待 Nacos 健康检查通过后启动业务服务：

```bash
docker compose up -d --build
docker compose ps
bash scripts/smoke-test.sh
```

三个服务分别注册为 `member-service`、`activity-service`、`registration-service`，统一使用默认命名空间和 `BOARDGAME_GROUP`。如设置自定义命名空间，必须先在控制台创建，并将实际 Namespace ID 写入 `.env` 的 `NACOS_NAMESPACE`。

真实 Token、Server identity 和管理员密码仅保存在本地 `.env`；Git 只提交 `.env.example`。不要截图或提交真实凭据。

## 2. 配置隔离并完成服务发现调用

本项目使用 `BOARDGAME_GROUP` 作为个人业务分组，三个服务通过环境变量读取注册中心地址、用户名、密码、命名空间和分组。

跨服务调用方向：

```text
registration-service
  ├─ DiscoveryClient.getInstances("member-service")
  │    └─ RestTemplate GET /api/members/{id}
  └─ DiscoveryClient.getInstances("activity-service")
       └─ RestTemplate POST /api/activities/{id}/reservations
```

`registration-service` 的 `BusinessClients` 每次业务操作都重新调用 `DiscoveryClient.getInstances(...)`，从当前实例列表中取一个实例，再使用 `ServiceInstance.getUri()` 拼接原有业务路径并发出 HTTP 请求。Nacos 只维护和提供实例信息，不转发业务请求。

连接超时为 2000ms，读取超时为 3000ms。实例列表为空时返回 503；成员或活动不存在时保留 404；活动名额已满等业务冲突保留 409。依赖校验失败不会继续新增本地报名记录。

本周只取一个实例演示动态寻址，不实现负载均衡、自动重试或熔断。没有将 Compose 服务名作为业务发现地址，也没有保留 `MEMBER_SERVICE_URL`、`ACTIVITY_SERVICE_URL` 两个固定地址配置。

## 3. 健康状态、下线与恢复

三个服务继续暴露 `/actuator/health`。需要区分：

- SDK 连接存活：表示客户端与 Nacos 的连接状态，不等于业务数据库和接口正常。
- Nacos 注册实例状态：表示注册中心依据注册/连接生命周期维护的实例状态，不保证业务请求一定成功。
- Actuator 应用健康：反映应用自身及配置的健康检查组件；数据库故障时可能返回 `DOWN`，但不能据此假定 Nacos 自动摘除实例。

在 Nacos 控制台的服务列表中选择默认命名空间和 `BOARDGAME_GROUP`，先确认三个服务各有健康实例，并记录实例 IP 和业务端口。执行下线验证时，在停止 `member-service` 后刷新该列表，观察对应实例消失或状态变化；恢复服务后等待实例重新出现。注册列表变化应以控制台实际观察为准。

执行完整业务验证：

```bash
python3 scripts/week07/verify.py smoke
```

脚本记录正常报名、停止 `member-service` 后的依赖失败、报名记录和活动名额未变化，以及恢复并重新注册后的成功请求。它会把实际请求和响应写入 `docs/homework/week-07/evidence/`，并在本页结果区域写入实际执行结果。

停止与恢复命令也可手动执行：

```bash
docker compose stop member-service
docker compose start member-service
```

SDK 缓存可能短暂保留旧地址；无实例或旧地址连接失败都应返回 503。服务发现不消除远端名额预留成功、本地报名保存失败的跨服务事务窗口，本周不实现分布式事务或自动补偿。

<!-- RESULT-START -->
实际执行时间：2026-11-06 13:30:01 +0800。三项服务健康接口均返回 HTTP 200 / UP；正常报名返回 HTTP 201，报名记录和活动 reserved 数量得到核对；停止 member-service 后，新报名返回 HTTP 503，报名记录与活动名额未变化；恢复并重新注册后，新报名再次返回 HTTP 201，活动 reserved 增至 2。详细请求与响应见 docs/homework/week-07/evidence/。
<!-- RESULT-END -->

## 4. 验证脚本、测试与截图

根目录执行：

```bash
bash scripts/smoke-test.sh
bash scripts/week07/test.sh
```

`smoke-test.sh` 检查 Nacos 控制台 HTTP 地址及三个服务的 Actuator 健康接口；任一请求失败或健康状态不是 `UP`，脚本以非零状态退出。`scripts/week07/test.sh` 检测本机 JDK 版本：JDK 25 时进入各服务运行 Maven Wrapper；本机只有 JDK 21 时，改用 Dockerfile 的 Temurin 25 构建阶段逐个执行测试，不启动 Nacos 或 MySQL。

单元测试分别进入 `services/member-service/`、`services/activity-service/`、`services/registration-service/` 执行 `./mvnw test`。测试使用 H2，并通过 `@MockitoBean DiscoveryClient` 模拟服务实例，不依赖真实 Nacos 或 MySQL。报名服务测试覆盖实例列表为空、实例地址变化、远端 404/409、依赖不可用以及失败时不写入本地报名。

截图保存至 `docs/homework/week-07/screenshots/`：

1. `01-nacos-services.png`：Nacos 控制台的 `BOARDGAME_GROUP` 服务列表，展示三个服务名、健康状态、实例 IP 和端口。
2. `02-discovery-code.png`：`BusinessClients.java`，展示 `DiscoveryClient.getInstances` 和使用实例 URI 发送 HTTP 请求。
3. `03-normal-registration.png`：正常报名请求及 201 响应、报名记录与活动 reserved 变化。
4. `04-service-down.png`：停止成员服务后报名请求返回 503，且本地报名和活动名额不变。
5. `05-service-recovered.png`：成员服务恢复注册后再次报名成功。
6. `06-smoke-tests.png`：根目录 `bash scripts/smoke-test.sh` 和单元测试结果。

截图必须来自本机真实运行；不要用示意图代替运行证据，不要展示 `.env`、密码或 Token。
