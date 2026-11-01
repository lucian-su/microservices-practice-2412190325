# Week06 课内：校园选课的独立课程目录服务

基于老师提供的 course-2026-W06-service-split 示例，迁移 catalog-service 的课程模型、Controller、Service、Repository 和测试。使用 com.zjgsu.scy.course 基础包，与课后桌游社服务独立。端口 8192。

本周课内只要求至少一个独立服务及启动验证，因此此工程使用 H2 内存库进行最小独立启动；不依赖学生服务或选课服务。H2 内存数据不保证容器重启后保留，仅用于课内边界验证。课后三个服务另用 MySQL 独立数据库。

在原仓库根目录运行：

```bash
python3 scripts/week06/verify.py class-up
```

代码截图：在 VS Code 打开 catalog-service/src/main/java/com/zjgsu/scy/course/controller/CourseController.java，显示包名、文件名和独立课程接口。其类注释标出 8192 端口；可同时打开 src/main/resources/application.yml 对照。

运行截图：

```bash
docker compose -f docs/homework/week-06/in-class/compose.yaml ps
curl -i http://localhost:8192/actuator/health
```

需要看到独立 catalog-service 运行，以及 HTTP 200 / UP。分别保存 screenshots/11-code.png、11-run.png。
课内题填实际座位号，上传一张代码图、一张运行图。不要求 GitHub、测试报告。
