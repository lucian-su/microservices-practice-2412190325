# Week 11：RabbitMQ 异步消息设计

## 1. 业务场景与领域事件

桌游社平台在报名成功后，需要生成一条通知记录。通知不是报名成功的必要前置条件，因此将通知处理从报名请求中拆出，交给 RabbitMQ 异步传递。

- 事件名称：`RegistrationCreated`
- 生产者：`registration-service`
- 消费者：`notification-service`
- Exchange：`boardgame.events`（Direct）
- Queue：`boardgame.registration.notification`
- Routing Key：`registration.created`
- 死信 Exchange：`boardgame.events.dlx`
- 死信 Queue：`boardgame.registration.dead`

## 2. 消息 JSON 示例

```json
{
  "eventId": "a9b8c7d6-e5f4-4321-9876-123456789abc",
  "registrationId": 101,
  "memberId": 12,
  "activityId": 25,
  "occurredAt": "2026-12-02T12:00:00Z"
}
```

字段说明：`eventId` 用于识别和去重；`registrationId` 是报名记录 ID；`memberId` 和 `activityId` 表示报名双方；`occurredAt` 记录事件发生时间。

## 3. 消息流程

1. `registration-service` 校验成员和活动，并保存报名记录。
2. 在同一业务事务中发布 Spring 应用事件 `RegistrationCreated`。
3. `@TransactionalEventListener(AFTER_COMMIT)` 只在报名事务提交后向 `boardgame.events` 发送消息。
4. RabbitMQ 根据 Direct Exchange 和 `registration.created` 路由到通知队列。
5. `notification-service` 消费消息，将通知写入 `notifications_db`，并记录消费日志。
6. `eventId` 是通知表主键，用于避免同一事件被重复处理。

## 4. 可靠性说明

消费者配置最多 3 次本地重试；超过重试次数且仍失败的消息不重新入队，而是通过死信交换机进入 `boardgame.registration.dead`，便于后续排查。消费者对已处理的 `eventId` 做幂等判断。

当前实现使用事务提交后发布消息，但没有引入 Transactional Outbox。因此，若数据库提交成功后、消息发送前 RabbitMQ 恰好不可用，事件仍存在丢失窗口。生产环境可进一步使用 Outbox + Relay 补足数据库与消息代理之间的原子性。

## 5. 运行与验证

```bash
bash scripts/week06/setup-env.sh
bash scripts/week07/setup-env.sh
docker compose config --quiet
docker compose up -d --build

docker compose ps
curl -fsS http://localhost:8093/actuator/health
curl -fsS http://localhost:8095/actuator/health
```

先查看已有成员和活动，取得有效 ID：

```bash
curl -fsS http://localhost:8091/api/members
curl -fsS http://localhost:8092/api/activities
```

准备一个存在的成员 ID 和一个仍可报名的活动 ID，且该成员尚未报名该活动：

```bash
bash scripts/message-test.sh <memberId> <activityId>
```

通知查询接口：`GET http://localhost:8095/api/notifications/member/{memberId}`。
RabbitMQ 管理界面：`http://localhost:15672`，使用本地 `.env` 中的 `RABBITMQ_USER` 和 `RABBITMQ_PASSWORD` 登录。
