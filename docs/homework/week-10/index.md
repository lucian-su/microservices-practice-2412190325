# 第十周作业：微服务配置管理

施晨煜 | 2412190325 | 计科2403

项目：桌游社活动管理与组队平台

GitHub：https://github.com/lucian-su/microservices-practice-2412190325

## 一、配置中心接入
报名服务新增 Nacos Config 依赖，集中管理数据库连接池参数和报名预警阈值，通过独立配置查询接口验证远程配置读取，不改变原有报名业务逻辑。

命令：`docker compose build registration-service`；`bash scripts/config-test.sh test 0.6`。

实际结果：报名服务构建成功，测试环境配置读取通过。

## 二、多环境配置管理
使用不同 Data ID 区分 dev、test、prod，通过 CONFIG_ENV 选择配置文件，无需修改 Java 源码或重新构建镜像即可切换环境。三个环境的阈值分别为 0.8、0.6、0.9。生产环境仅完成配置设计，未独立运行验证。

命令：`CONFIG_ENV=test docker compose up -d --no-deps --no-build --force-recreate registration-service`；`bash scripts/config-test.sh test 0.6`。

实际结果：environment=test，warningThreshold=0.6，验证通过。

## 三、动态配置刷新
通过 Nacos 配置监听和 RefreshScope 实现运行时刷新。将测试环境阈值从 0.6 修改为 0.75，服务读取新值，容器 ID 和启动时间保持一致，无需重启或重新打包。实验结束后恢复 0.6 并验证成功。

命令：`bash scripts/config-test.sh test 0.6`；通过 Nacos V3 管理接口发布新值；`bash scripts/config-test.sh test 0.75`。

## 四、配置安全管理
数据库密码、Nacos 管理员密码及认证密钥通过本地 .env 注入容器，不在业务配置中硬编码真实密码。.env.example 提供环境变量模板，提交前检查 Git 忽略规则及已跟踪文件，防止真实密钥进入公开仓库。Nacos 仅保存非敏感配置。

详见 [配置中心设计说明](../../configuration.md)。

## 实验截图

![课内配置代码](screenshots/01-course-config-code.png)

![课内配置列表](screenshots/02-course-nacos-config.png)

![个人配置中心](screenshots/03-personal-nacos-config.png)

![开发环境验证](screenshots/04-dev-config-test.png)

![测试环境验证](screenshots/05-test-config-test.png)

![动态刷新验证](screenshots/06-dynamic-refresh.png)
