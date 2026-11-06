# Week 07 课内实践：校园选课系统服务注册与发现

## 业务服务

| 服务 | Nacos 服务名 | 端口 | 分组 |
|---|---|---:|---|
| 学生服务 | `user-service` | 8081 | `COURSE_GROUP` |
| 课程目录服务 | `catalog-service` | 8082 | `COURSE_GROUP` |
| 选课服务 | `enrollment-service` | 8083 | `COURSE_GROUP` |

选课服务的 `ServiceLocator` 使用 `DiscoveryClient.getInstances(serviceName)` 获取实例 URI；`EnrollmentService` 再通过 `RestTemplate` 调用学生校验和课程名额接口。仅访问 Compose 服务名不属于 Nacos 服务发现。

## 首次启动

在本目录执行：

```bash
bash scripts/setup-env.sh
```

脚本会生成数据库密码、Nacos Token、Server identity 和管理员密码，真实凭据只保存在本机 `.env`。若 Maven Central 握手失败，在 `.env` 中设置 `MAVEN_USE_PROXY=true`，使用 `host.docker.internal:7897` 的 Maven 代理。

```bash
docker compose up -d nacos
```

访问 `http://localhost:18080/`，初始化用户名 `nacos` 的管理员密码，使用 `.env` 中的 `NACOS_PASSWORD`。随后：

```bash
docker compose up -d --build
docker compose ps
bash scripts/smoke-test.sh
bash scripts/test.sh
```

端口含义：控制台 `18080 -> 8080`，HTTP 服务端口 `8848`，SDK gRPC 端口 `9848`。三个业务服务均注册到默认命名空间、`COURSE_GROUP`。个人项目也使用本机 18080/8848/9848 端口，两套 Nacos 不要同时启动；完成课内实践后先执行 `docker compose down`，再启动个人项目。

## 课内业务验证

先创建学生：

```bash
curl -i http://localhost:8081/api/students \
  -H 'Content-Type: application/json' \
  -d '{"studentNumber":"20260001","name":"Zhang San","major":"Software Engineering"}'
```

再创建课程（容量为 1）：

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

复制两个响应中的真实 `id`，执行选课：

```bash
STUDENT_ID='替换为学生 id'
COURSE_ID='替换为课程 id'
curl -i http://localhost:8083/api/enrollments \
  -H 'Content-Type: application/json' \
  -d "{\"studentId\":\"$STUDENT_ID\",\"courseId\":\"$COURSE_ID\"}"
curl "http://localhost:8083/api/enrollments/student/$STUDENT_ID"
curl "http://localhost:8082/api/courses/$COURSE_ID"
```

预期首次选课返回 `201`，选课列表中出现记录，课程 `enrolled` 增加为 1。实际提交截图必须来自本机真实运行结果。

## 学习通提交

- 座位号：填写实际课堂座位号，不要猜。
- 代码截图：`enrollment-service/src/main/java/com/zjgsu/scy/course/service/ServiceLocator.java` 和 `EnrollmentService.java`，同屏显示发现服务实例及基于实例 URI 的 HTTP 调用。
- 运行截图：Nacos 控制台默认命名空间的 `COURSE_GROUP` 服务列表，以及选课接口返回 `201` 的请求/响应。
