# Course 微服务（第 07 周）

依据[第 07 周课堂实践](../../../slides/07/practice.qmd)，在第 06 周拆分结果上加入 Nacos 注册与发现，保留原有模型和接口。

| 工程 | 默认端口 | 数据库 | 模型 |
|------|----------|--------|------|
| `user-service/` | 8081 | `user_db` | `Student` |
| `catalog-service/` | 8082 | `catalog_db` | `Course`、`Instructor`、`ScheduleSlot` |
| `enrollment-service/` | 8083 | `enrollment_db` | `Enrollment`、`EnrollmentStatus` |

每个服务只访问自己的 Repository。选课记录只保存 `studentId`、`courseId`，不跨库建外键。
选课服务通过 `RestTemplate` 校验学生并请求课程服务占用或释放名额。
三个服务注册到 Nacos 的 `COURSE_GROUP`；选课服务通过 `DiscoveryClient` 获取实例地址后发送 HTTP 请求。
每次调用取当前实例列表中的第一个实例，不等于负载均衡；不加入配置中心、Feign、网关、消息或分布式事务。
版本见[课程技术栈](../../../docs/TECH_STACK.md)。

## 启动与检查

在本目录执行：

```bash
bash scripts/setup-env.sh
docker compose up -d nacos
```

等待 Nacos 启动，打开 <http://localhost:18080/>，初始化 `nacos` 管理员密码，
必须与 `.env` 中的 `NACOS_PASSWORD` 一致。然后启动应用：

```bash
docker compose up -d --build
docker compose ps
bash scripts/smoke-test.sh
```

等待三个数据库健康、三个应用启动后再测试。若 Maven Central 握手失败，在本地 `.env` 中设置 `MAVEN_USE_PROXY=true`，使用 `host.docker.internal:7897` 的 Maven 代理配置；脚本失败时用 `docker compose logs` 查看启动情况后重试。
应用等待 Nacos 管理员登录可用后启动；首次启动必须先初始化管理员。
控制台使用 18080 映射容器 8080，HTTP API 使用 8848，客户端 gRPC 使用 9848；服务连接 `nacos:8848`。
MySQL 不发布宿主机端口，三个服务分别使用独立账号和数据卷。
若确实需要与个人桌游社微服务项目同时运行，请在 `.env` 中将 `USER_PORT`、`CATALOG_PORT`、`ENROLLMENT_PORT` 改成空闲端口，
同时更改 `NACOS_CONSOLE_PORT`、`NACOS_HTTP_PORT`、`NACOS_GRPC_PORT`（例如 28080、18848、19848），
并相应设置健康检查脚本的 `USER_URL`、`CATALOG_URL`、`ENROLLMENT_URL`、`NACOS_CONSOLE_URL`。
容器网络内的端口不变；本机 SDK 使用映射端口时，gRPC 映射端口须等于 HTTP 端口加 1000。

## 顺序验证选课与退课

创建学生：

```bash
curl -i http://localhost:8081/api/students \
  -H 'Content-Type: application/json' \
  -d '{"studentNumber":"20260001","name":"Zhang San","major":"Software Engineering"}'
```

创建容量为 1 的课程：

```bash
curl -i http://localhost:8082/api/courses \
  -H 'Content-Type: application/json' \
  -d '{
    "code":"MS2026","title":"Microservices",
    "instructor":{"id":"T001","name":"Teacher","email":"teacher@example.com"},
    "schedule":{"dayOfWeek":"MONDAY","startTime":"08:00","endTime":"09:35"},
    "capacity":1
  }'
```

分别复制响应的 `id`，然后选课：

```bash
STUDENT_ID='替换为学生 id'
COURSE_ID='替换为课程 id'
curl -i http://localhost:8083/api/enrollments \
  -H 'Content-Type: application/json' \
  -d "{\"studentId\":\"$STUDENT_ID\",\"courseId\":\"$COURSE_ID\"}"
curl "http://localhost:8083/api/enrollments/student/$STUDENT_ID"
curl "http://localhost:8082/api/courses/$COURSE_ID"
```

预期选课返回 201，学生有一条记录，课程 `enrolled` 为 1。
同一学生重复选课返回 409；再创建另一位学生，选择已满课程也返回 409；不存在的学生或课程返回 404。
复制选课响应的 `id` 后退课：

```bash
ENROLLMENT_ID='替换为选课记录 id'
curl -i -X DELETE "http://localhost:8083/api/enrollments/$ENROLLMENT_ID"
curl "http://localhost:8083/api/enrollments/student/$STUDENT_ID"
curl "http://localhost:8082/api/courses/$COURSE_ID"
```

预期退课返回 204，选课列表为空、课程 `enrolled` 为 0，之后可重新选课。
学生和课程原有的列表、按 ID 查询接口仍保留。

## 内部调用与失败边界

| 调用 | 作用 |
|------|------|
| `GET /api/students/{id}` | 校验学生 |
| `POST /api/courses/{id}/seats` | 占用一个名额，成功 204，满员 409 |
| `DELETE /api/courses/{id}/seats` | 释放一个名额，成功 204 |

选课服务先检查重复，再校验学生、占用名额，最后保存本地记录；退课先释放名额，再删除本地记录。
无效请求返回 400；远端 404/409 传回客户端；连接失败、超时或远端服务故障返回 503。

**这是顺序业务基线，不是生产级一致性方案：**

- `@Transactional` 只覆盖本服务数据库。远端占用名额后本地保存失败，会留下计数差异；退课也有相同窗口。
- 写请求超时可能意味着远端已提交，不能据此断定“没有执行”。占用/释放名额不是幂等请求，不应盲目重试。
- 当前没有锁、请求去重或自动补偿，不保证并发选课不超卖，不能将顺序满员测试当成并发正确性证明。
- 内部名额接口用于服务协作，直接调用可能造成计数与选课记录不符；本周尚未引入认证或网关。

## 测试与数据库隔离

```bash
bash scripts/test.sh
```

测试使用 H2，关闭真实注册并模拟 `DiscoveryClient`，不需要启动 Nacos。选课测试只注入本地选课 Repository，通过模拟 HTTP 验证学生不存在、满员、重复选课、
退课和远端写入后响应超时；不再注入另两个服务的 Repository。Docker 构建也运行测试。

可分别进入数据库，用该服务在 `.env` 中配置的密码执行 `SHOW TABLES;`：

```bash
docker compose exec user-db mysql -ucourse -p user_db
docker compose exec catalog-db mysql -ucourse -p catalog_db
docker compose exec enrollment-db mysql -ucourse -p enrollment_db
```

应分别只有学生、课程、选课相关的表。
直接运行 Maven 时，为各工程提供 `DB_URL`、`DB_USER`、`DB_PASSWORD`，然后执行 `./mvnw spring-boot:run`；
还需设置 `NACOS_SERVER_ADDR`（默认 `localhost:8848`）、`NACOS_USERNAME`（默认 `nacos`）、
`NACOS_PASSWORD`。Maven 不自动读取根目录 `.env`。
`NACOS_NAMESPACE` 留空表示默认命名空间；自定义时须先在控制台创建，并填入 ID 而非显示名称。
三个服务的 Namespace 和 Group 必须一致；全容器与全本机运行任选其一，勿混用不可互访的注册地址。

## 注册与故障验证

在控制台的默认命名空间、`COURSE_GROUP` 中确认三个服务各有健康实例。
健康检查和注册列表只用于辅助判断，须完成选课与退课请求才能验证业务调用链。
业务 HTTP 请求由服务直接发送，不经过 Nacos 转发。

1. 停止 `user-service`，等实例下线后，为尚未选课的学生提交选课应返回 503，不产生选课记录。
2. 恢复用户服务、停止 `catalog-service` 后，选课和已有记录的退课应返回 503，原有选课记录应保留。
3. 恢复目录服务，等重新注册后再次选课、退课应成功，无须修改选课服务地址。

使用 `docker compose stop <服务名>`、`docker compose start <服务名>` 操作。
SDK 可能短暂保留旧地址，连接失败仍应返回 503；不能把不可用解释成“学生或课程不存在”。
若注册存在但调用失败，检查实例 IP/业务端口能否互访、Namespace 和 Group 是否一致。
测试还覆盖空实例列表和地址变化，不自动重试写请求。

`docker compose down` 保留数据；`docker compose down -v` 会清空本实验数据卷，使用前确认无需保留。
已有数据卷的 MySQL 密码不会随 `.env` 自动修改。
Nacos 管理员密码也不会随 `.env` 自动修改，需在控制台同步修改。
