# Todo 微服务：第 09 周

在第 08 周服务通信的基础上增加 API 网关、账号登录和 JWT 认证。
用户和待办服务仍使用独立数据库，并注册到 Nacos 的 `TODO_GROUP`。
业务入口为 `gateway-service` 的 8080 端口；业务服务和数据库不向宿主机发布端口。

## 启动

需要 Docker Compose、curl、jq 和 openssl。在本目录执行：

```bash
cp .env.example .env
openssl rand -base64 64 | tr -d '\n'; echo
openssl rand -base64 32
openssl rand -hex 16
```

编辑 `.env`：依次将上述输出填入 `JWT_SECRET`、`NACOS_AUTH_TOKEN`
和 `NACOS_AUTH_IDENTITY_VALUE`，并填写数据库密码、`NACOS_PASSWORD`
和 `DEMO_USER_PASSWORD`。不要提交 `.env`。

```bash
docker compose up -d nacos
```

首次启动时访问 <http://localhost:18080/> 初始化 Nacos 管理员，密码必须与
`NACOS_PASSWORD` 一致。随后执行：

```bash
docker compose up -d --build
docker compose ps
export DEMO_USER_PASSWORD='替换为用户密码'
bash scripts/smoke-test.sh
```

首次启动用户服务时会创建 `user1`，密码仅以 BCrypt 哈希保存；已有账号不会因
环境变量变更而重设密码。若与选课工程同时运行，调整 `GATEWAY_PORT` 和 Nacos
的三个宿主机端口。

## 登录与访问

```bash
curl -i -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"user1","password":"替换为用户密码"}'
curl -i http://localhost:8080/api/todos \
  -H 'Authorization: Bearer 替换为返回的 token'
```

未登录访问受保护接口返回 401。网关清除客户端的身份请求头，再写入经过签名验证的身份。
本示例展示网关认证，不是完整的生产安全方案：下游尚需资源级授权、服务身份验证
及网络策略，不能仅凭关闭宿主机端口信任内部网络。不要在截图中泄露令牌或密码。

## 测试

```bash
bash scripts/test.sh
```

测试使用 H2 和模拟依赖，不需要运行 Nacos。依赖版本见
[课程技术栈](../../../docs/TECH_STACK.md)；完整的第 08 周步骤可查看 `2026-W08-service-communication`，
删除一致性演示见 [DELETE_CONSISTENCY.md](docs/DELETE_CONSISTENCY.md)。

## 熔断扩展：故障与恢复

本版本在对应周次的原始示例上，为 `UserClient.findById` 加入 Resilience4j 熔断。
用户不存在返回 404，不计入失败率；用户服务故障或熔断器打开时返回 503，不创建待办。
熔断统计最近 10 次调用，至少调用 5 次且失败率达到 50% 时打开，等待 60 秒后允许 3 次试探调用。
本教学示例关闭额外隔离、线程池和 TimeLimiter，保留 Feign 的连接及读取超时；不自动重试写操作。
其他远程调用没有因此自动获得熔断保护。

先按前文启动环境并设置 `DEMO_USER_PASSWORD`，登录后保存 Token 和用户 ID（同一终端执行）：

```bash
GATEWAY_URL=${GATEWAY_URL:-http://localhost:8080}
LOGIN_BODY=$(jq -n --arg password "$DEMO_USER_PASSWORD" \
  '{username:"user1",password:$password}')
TOKEN=$(curl -fsS "$GATEWAY_URL/api/auth/login" \
  -H 'Content-Type: application/json' -d "$LOGIN_BODY" | jq -er '.token')
USER_ID=$(curl -fsS "$GATEWAY_URL/api/users" \
  -H "Authorization: Bearer $TOKEN" \
  | jq -er '.[] | select(.username == "user1") | .id')
```

使用演示覆盖文件重建调用方，仅向本机开放指标访问端口。端口冲突时设置
`CIRCUITBREAKER_PORT`，下面的指标地址也需相应更改。不要在正式部署中开放此端口。

```bash
docker compose -f docker-compose.yml -f compose.circuitbreaker.yml \
  up -d --build todo-service
```

等待调用方就绪，再停止用户服务并连续发起创建待办请求：

```bash
docker compose stop user-service
for i in {1..7}; do
  curl -sS -o /dev/null -w '%{http_code}\n' "$GATEWAY_URL/api/todos" \
    -H "Authorization: Bearer $TOKEN" \
    -H 'Content-Type: application/json' \
    -d "{\"userId\":\"$USER_ID\",\"title\":\"CB $i\"}"
done
curl -sG http://localhost:18082/actuator/metrics/resilience4j.circuitbreaker.state \
  --data-urlencode 'tag=name:UserClientfindByIdString' \
  --data-urlencode 'tag=state:open'
```

请求返回 503，OPEN 指标的 `value` 为 1.0。只有 503 不足以证明已经熔断；
还可查看 `resilience4j.circuitbreaker.not.permitted.calls`，确认有请求被直接拒绝。

执行 `docker compose start user-service`，等用户服务在 Nacos 中恢复健康，
并等熔断打开满 60 秒，再执行以下命令。Token 过期时先重新登录。

```bash
for i in {1..3}; do
  curl -sS -o /dev/null -w '%{http_code}\n' "$GATEWAY_URL/api/todos" \
    -H "Authorization: Bearer $TOKEN" \
    -H 'Content-Type: application/json' \
    -d "{\"userId\":\"$USER_ID\",\"title\":\"Recovery $i\"}"
done
curl -sG http://localhost:18082/actuator/metrics/resilience4j.circuitbreaker.state \
  --data-urlencode 'tag=name:UserClientfindByIdString' \
  --data-urlencode 'tag=state:closed'
docker compose up -d todo-service
```

成功请求返回 201 并实际创建待办，CLOSED 指标的 `value` 为 1.0。
最后一条命令移除演示端口映射，恢复默认部署。后续章节的消息和通知仍按该周实现处理。
