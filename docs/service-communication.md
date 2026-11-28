# Week 08 服务通信与负载均衡

项目：桌游社活动管理与组队平台｜施晨煜 2412190325

## 业务流程与服务边界

选择“成员报名活动”。registration-service 拥有报名数据；member-service 拥有成员资料；activity-service 拥有活动、容量和预留记录。报名必须在校验成员和占用活动名额后才能保存，不能仅在报名数据库中写一行。

```mermaid
sequenceDiagram
    participant U as 客户端
    participant R as 报名服务
    participant M as 成员服务
    participant A as 活动服务
    U->>R: POST /api/registrations
    R->>M: Feign GET /api/members/{id}
    M-->>R: 成员状态和实例标识
    R->>A: Feign POST /api/activities/{id}/reservations
    A-->>R: reservationId
    R->>R: 保存报名记录
    R-->>U: 201 JSON
```

Nacos 提供服务发现，调用方使用 Spring Cloud LoadBalancer 选择实例。Nacos 不转发业务 HTTP 请求，也不保证分布式事务。客户端未指定 `url`，使用 `@FeignClient(name="member-service")` 和 `@FeignClient(name="activity-service")`。

## 接口与数据归属

| 调用方 | 被调用方 | 方法、路径 | 结果 |
|---|---|---|---|
| registration-service | member-service | GET /api/members/{id} | 成员 id、active；404 不存在 |
| registration-service | activity-service | POST /api/activities/{id}/reservations | 输入 requestKey，返回 reservationId、activityId |
| 外部客户端 | registration-service | POST /api/registrations | 输入 memberId、activityId；成功 201 |
| 外部客户端 | registration-service | GET /api/registrations | JSON 列表，可检查失败前后数量 |

## OpenFeign 与失败处理

依赖 `spring-cloud-starter-openfeign`、`spring-cloud-starter-loadbalancer`；启动类增加 `@EnableFeignClients`。BusinessClients 校验远端响应并转换错误：不存在返回 404；业务冲突或活动满员返回 409；连接失败、超时、无实例或下游服务异常返回 503 JSON。失败时不写入本地报名，也不伪造成功记录。

连接超时默认 2000ms，读取超时默认 3000ms，可通过 `.env` 的 `HTTP_CONNECT_TIMEOUT_MS`、`HTTP_READ_TIMEOUT_MS` 调整。明确配置 `Retryer.NEVER_RETRY` 与 `spring.cloud.loadbalancer.retry.enabled=false`，防止写操作被自动重复执行。本次实现超时和明确失败响应；没有声称实现熔断器。

RequestInterceptor 传递 `X-Request-Id`。服务端过滤器在响应与日志中写入 `X-Instance-Id`、`X-Request-Id`。报名服务只记录选中的实例标识、业务 ID 与请求 ID，不输出密码或完整响应内容。

参考：[Spring Cloud OpenFeign 官方文档](https://docs.spring.io/spring-cloud-openfeign/reference/spring-cloud-openfeign.html)。

## 两实例与分发证据

| Compose 服务 | Nacos 服务名 | 容器端口 | 宿主机端口 | 实例标识 |
|---|---|---:|---:|---|
| member-service | member-service | 8091 | 8091 | member-a |
| member-service-2 | member-service | 8091 | 8094 | member-b |
| activity-service | activity-service | 8092 | 8092 | activity-a |
| registration-service | registration-service | 8093 | 8093 | registration-a |

两个成员实例连接相同的 members_db，不能各有独立数据库。Compose 保留原项目名和 MySQL 卷名，以继续使用 Week07 数据。报名服务不写死成员实例地址。E2E 通过八次独立报名触发真正的 Feign 调用，核对报名服务日志中的请求 ID 和 `instance=member-a/member-b`；只展示 Nacos 注册列表不能证明分发。默认轮询的起点可能变化，不要求第一个请求必须命中 a。

## 写入超时与一致性边界

本地 `@Transactional` 不能回滚远端预留。可能发生“活动服务提交预留，响应丢失或超时，报名服务没有保存”的情况。因此 503 仅表示本次报名未确认成功，不能推断远端没执行。活动服务使用 `活动ID:成员ID` 作为稳定 requestKey，在数据库事务与活动行锁内检查已有预留；同一键返回相同 reservationId，不重复扣减容量。

相同业务键可用于人工核对和受控恢复；没有后台自动对账、跨库事务或通用补偿机制。若预留成功但本地保存失败，也可能留下远端预留，需要核对。本项目不能宣称端到端 exactly-once。校园选课示例的占座/释放接口没有相同的幂等键，更不应盲目重试其写操作。

## 运行与验证

从仓库根目录运行：

```bash
bash scripts/week08/setup-env.sh
docker compose config --quiet
docker compose up -d --build --wait
bash scripts/week08/test.sh
bash scripts/e2e-test.sh
```

如果是全新 Nacos 卷，先仅启动 Nacos，并在本机控制台使用 `.env` 中的 NACOS_PASSWORD 初始化管理员，然后再启动业务服务；Week07 已初始化的原卷直接复用。参见 [Nacos3.2鉴权说明](https://nacos.io/docs/v3.2/manual/admin/auth/)。

E2E 会创建带唯一编号的测试成员和活动，停止并恢复两个成员实例，再停止并恢复活动服务。应在课程演示环境执行。脚本有恢复清理逻辑，不执行 `down -v`，不删除已有数据。

## 本次实测范围

本次交付附 25 项通过的 Maven 测试及真实终端截图。业务 E2E 使用 Java25、Nacos3.2.4 与共享 H2 TCP 测试数据库；这是实际多进程 HTTP 通信，不是模拟服务器代替业务服务。FeignHttpTest 另用轻量 HTTP 测试端点验证客户端负载均衡和写超时语义。

Docker Compose 配置通过静态解析；当前环境没有 Docker 守护进程，因此 Docker 镜像构建、MySQL 运行、现有卷升级及 Mac 上的启动仍需实机验证。截图明确标明测试运行环境，不能解释为 Docker/MySQL 已运行成功。原始证据与执行结果见 `docs/homework/week-08/evidence/`。
