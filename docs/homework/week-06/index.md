# Week06：微服务拆分（课后）

姓名：施晨煜；学号：2412190325。

## 服务拆分设计

依据业务边界拆为 member-service、activity-service、registration-service。单体 monolith/ 保留；三个服务分别位于根目录 services/。详细职责、数据所有权、调用关系和架构图见 ../../microservices-design.md。

## 代码拆分

三个工程均有独立 pom.xml、配置、Controller、Service、Repository、实体、DTO 与测试。基础包分别为 com.zjgsu.scy.member、com.zjgsu.scy.activity、com.zjgsu.scy.registration。

报名流程使用 RestTemplate 真实访问成员与活动服务，包含连接和读取超时。依赖不存在返回 404，不可用返回 503，不插入本地报名。活动服务使用本地锁和请求键处理名额预留；不跨服务访问 Repository。

```bash
for s in member-service activity-service registration-service; do
  (cd services/$s && bash mvnw test) || break
done
```

本机执行测试需 Java 25；容器构建会自动执行每个服务的测试，无需本机安装 Java / Maven。

## 本地编排

根目录 compose.yaml 启动三个服务与一个 MySQL 8.4.11 容器。MySQL 为每个服务创建独立库和账号；所有账号仅授权自己的库。命名卷 week06-data 保留数据，容器通过 member-service、activity-service、mysql 等服务名通信。

```bash
bash scripts/week06/setup-env.sh
python3 scripts/week06/verify.py up
```

初始化脚本仅在空数据卷首次启动时执行。不要修改已有 .env 中的数据库密码，也不要使用 down -v。旧 Week05 编排保存在 compose.week05.yaml，使用其原项目名称和数据卷，与本周新数据库分开。

## 验证

```bash
bash scripts/smoke-test.sh
```

脚本从仓库根目录运行，依次验证三个健康接口、完整报名流程、成员/活动不存在、成员服务停止后报名失败。故障测试用 try/finally 恢复成员服务。每个失败场景均比较报名记录和活动名额，日志记录真实 URL、请求、状态码、响应及检查结果；最后以独立账号查询各自数据库。

远端活动预留成功后，本地报名数据库异常会形成不一致；本地 @Transactional 不能回滚远端。请求键只防止同一预留重复执行，不能代替跨服务事务。详细分析见设计文档。

## 本机实际结果

<!-- RESULT-START -->
验证时间：2026-11-02 00:27:47 +0800。成员 ID=1，活动 ID=1，报名 ID=1。三个健康接口 HTTP 200；跨服务报名 HTTP 201；依赖资源不存在 HTTP 404；停止成员服务后 HTTP 503，报名记录和活动名额均未变化，最后恢复成员服务。独立账号已查询各自数据库。
<!-- RESULT-END -->

## 证据

- 课内：in-class/screenshots/11-code.png、11-run.png。
- 课后代码：screenshots/12-code.png。
- 编排：screenshots/12-compose.png（可补充 12-databases.png）。
- 验证：screenshots/12-health.png、12-flow.png、12-missing.png、12-unavailable.png。
- 实际日志：after-class/evidence/；截图由本人在终端和编辑器实际操作后保存。
