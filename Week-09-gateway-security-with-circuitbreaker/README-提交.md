# Week 09 网关认证与熔断实验

施晨煜 · 2412190325

| 分类 | 工程 | 验收内容 |
| --- | --- | --- |
| 课内 | course | 选课服务，经网关登录，验证学生与管理员权限，演示学生查询熔断及选退课恢复 |
| 课后 | todo | 待办服务，经网关登录，验证用户与待办路由，演示用户查询熔断及待办创建恢复 |

## 运行

打开 Docker Desktop。在解压后的目录中打开终端，执行 `bash run-week09.sh`。需要 Docker Compose、curl、jq、openssl。已有 Xcode Command Line Tools 的 Mac 也可生成 PNG。两套工程使用独立项目名和端口。可用 `bash run-week09.sh course` 或 `bash run-week09.sh todo` 单独重跑。首次运行要下载并构建镜像，熔断恢复各等待至少 62 秒。

## 实验凭证

每套工程完成后，凭证写入其自身的 `screenshots/`。PNG 是根据本次实跑终端输出排版生成，TXT 保存对应原始输出。截图和日志均不会打印密码及 JWT。

| 文件 | 验收点 |
| --- | --- |
| 01-services | Compose 服务列表及 Nacos 管理员登录确认 |
| 02-gateway | 未登录 401、登录及受保护路由。选课工程包含学生创建课程 403、管理员创建课程 201 |
| 03-breaker-open | 用户服务停止，连续请求返回 503，OPEN 指标为 1 |
| 04-breaker-closed | 用户服务恢复，三次试探创建返回 201，CLOSED 指标为 1。选课工程同时验证退课 204 |

提交工程和生成的凭证时排除 `.env.week09-local`，其中包含本次运行生成的密钥及密码。
