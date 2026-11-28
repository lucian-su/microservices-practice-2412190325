# 配置中心设计说明

项目：桌游社活动管理与组队平台。Nacos 3.2.4，命名空间 public，Group BOARDGAME_GROUP。

| Data ID | 用途 |
|---|---|
| common-mysql.yaml | 公共数据库连接池配置 |
| registration-service-dev.yaml | 开发环境，阈值 0.8 |
| registration-service-test.yaml | 测试环境，阈值 0.6 |
| registration-service-prod.yaml | 生产环境，阈值 0.9 |

通过 CONFIG_ENV 选择环境，默认 dev。spring.config.import 导入配置，refreshEnabled=true 配合 @RefreshScope 实现动态刷新。验证接口 GET /api/config/info。

真实数据库密码、Nacos 密码和认证密钥保存在本地 .env；.env.example 仅提供模板。Nacos 仅保存非敏感参数。
