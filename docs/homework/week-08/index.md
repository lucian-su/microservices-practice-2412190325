# 第八周作业

施晨煜｜2412190325｜桌游社活动管理与组队平台

公开仓库：https://github.com/lucian-su/microservices-practice-2412190325

## 选择一个跨服务业务流程

采用成员报名活动：报名服务通过成员服务校验有效成员，通过活动服务预留名额，获取预留编号后才保存报名。服务与数据表按业务归属拆分。调用链图和接口表见 [service-communication.md](../../service-communication.md)。

运行命令：根目录 `docker compose up -d --build --wait`，随后 `bash scripts/e2e-test.sh`。成功流程返回 201 JSON，同时活动 reserved 增加。异常流程在保存前中止。

## 使用 OpenFeign

MemberClient、ActivityClient 用服务名声明 HTTP 调用，启动类启用 Feign。移除报名工程的手动 DiscoveryClient 取首实例与 RestTemplate 调用。配置超时、禁用自动重试，将 404/409/503 转换为明确 JSON 错误。

代码：`services/registration-service/src/main/java/com/zjgsu/scy/registration/client/`。

验证：`bash scripts/week08/test.sh` 和 `bash scripts/e2e-test.sh`。截图 `01-feign-code.png`、`02-registration-flow.png`。

## 负载均衡验证

根 Compose 新增 member-service-2，宿主机 8094 映射其容器 8091，服务发现名仍是 member-service。两个实例共享 members_db。每次报名的请求 ID 沿 Feign 调用传递，调用方日志记录远端返回的实例标识。

E2E 运行八次报名，断言调用方日志中同时出现 member-a、member-b，生成 `evidence/02-load-balancer.log`；这证明真正的业务请求到达两个实例。截图 `03-load-balancer.png`。

## 测试

Maven 测试共 25 项，失败 0、错误 0、跳过 0。其中个人项目 16 项、校园选课 9 项。覆盖成功、重复、成员不存在或未激活、活动不存在或满员、依赖错误、本地不落库、响应校验、真实 Feign HTTP 双实例、远端写后超时且不自动重试。校园工程另覆盖退课释放失败保留本地记录。

根目录 `bash scripts/e2e-test.sh` 验证正常报名、重复 409、同键预留幂等、两成员实例停机 503、报名数和名额数不变、恢复 201、活动服务停机 503 及写结果未知提示。

截图 `04-failure-recovery.png`、`05-tests.png`。原始构建日志、测试统计 JSON 和 E2E 日志位于 evidence。

## 证据环境与尚待实机确认项

终端截图来自本次真实 Linux 终端。实测运行 Java25 + Nacos3.2.4 + 共享 H2 TCP；本环境没有 Docker 守护进程。Compose 静态解析通过；不能把这些截图当作 Docker/MySQL 实测截图。Mac 上需执行本文开头的 Compose 与 E2E 命令，成功后可补充 `06-mac-compose.png`。提交到 GitHub 和作业系统需要在本人环境完成。

课堂实践位于 `course-practice/week-08`，截图位于 `in-class/screenshots`。座位号必须按实际课堂填写。
