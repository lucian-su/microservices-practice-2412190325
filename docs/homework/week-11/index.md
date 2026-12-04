# Week 11：异步消息

## 1. 设计领域事件

本项目选择“报名成功后生成活动通知”作为异步场景。`registration-service` 是消息生产者，`notification-service` 是消息消费者。事件为 `RegistrationCreated`，使用 Direct Exchange `boardgame.events`，Routing Key 为 `registration.created`，目标队列为 `boardgame.registration.notification`。消息 JSON 示例和字段说明见 `docs/messaging.md`。

关键结论：报名校验与报名记录保存仍由原有报名服务负责；通知生成通过消息异步执行，避免把非关键通知处理放进报名请求链路。

## 2. 集成 RabbitMQ

在根目录 `compose.yaml` 中加入 `rabbitmq:4.3.6-management`、`notification-db-init` 和 `notification-service`。生产者在报名事务提交后发送事件，消费者最多重试 3 次，失败消息进入死信队列。通知记录存储在独立的 `notifications_db` schema 中，不与成员、活动、报名表混用。

运行命令：

```bash
bash scripts/week06/setup-env.sh
bash scripts/week07/setup-env.sh
docker compose up -d --build
```

## 3. 可观察证据

需要采集并保存到 `docs/homework/week-11/screenshots/`：

1. RabbitMQ 管理界面中 `boardgame.registration.notification` 队列及消息统计。
2. `registration-service` 日志中的 `Sent RegistrationCreated event`。
3. `notification-service` 日志中的 `Consumed RegistrationCreated event`。
4. 通知查询接口返回包含本次 `registrationId` 的记录。

## 4. 测试

先通过 `GET /api/members`（8091）和 `GET /api/activities`（8092）查看可用数据，再使用 `scripts/message-test.sh <memberId> <activityId>` 创建一次真实报名，并轮询通知查询接口，验证消息从生产者发送、RabbitMQ 路由到消费者处理的完整链路。测试要求成员和活动已存在，且该成员尚未报名该活动。

测试结果：已完成本机端到端验证。报名接口返回 HTTP 201，registrationId=17；生产者成功发送 RegistrationCreated 事件，消费者成功接收并保存通知；通知查询接口返回对应记录，registrationId=17。RabbitMQ 通知队列消费者数量为 1。
