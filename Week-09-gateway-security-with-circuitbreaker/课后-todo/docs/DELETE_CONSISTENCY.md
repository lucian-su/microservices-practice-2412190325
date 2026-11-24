# 删除用户时的数据一致性

对应[第 06 周“跨服务数据一致性”](../../../../slides/06/index.qmd#data-consistency)。
两个数据库独立提交，用户服务的 `@Transactional` 只能回滚 `user_db`，无法撤销已通过 HTTP 提交的 `todo_db` 修改。

## 准备

按照[启动说明](../README.md)启动后，将 `.env` 中的 `SPRING_PROFILES_ACTIVE=` 改成
`SPRING_PROFILES_ACTIVE=demo`，再执行：

```bash
docker compose up -d user-service
docker compose logs user-service
```

等待用户服务重新启动。只有 `demo` profile 提供 `DELETE /demo/users/{id}?strategy=...`。
这些接口刻意允许产生不一致，用于课堂演示；关闭演示时把配置改回空值，再重新创建用户服务。
本示例无认证，只应运行在可信的本地实验环境。

**每个场景重新创建一组用户和待办。** 用户名需不同，例如 `unsafe-user`、`soft-user`、`cascade-user`、`failure-user`：

```bash
curl -i http://localhost:8081/api/users \
  -H 'Content-Type: application/json' \
  -d '{"username":"unsafe-user","email":"unsafe@example.com"}'
```

把响应中的 `id` 填入变量，再创建一条待办：

```bash
USER_ID='替换为刚创建的用户 id'
curl -i http://localhost:8082/api/todos \
  -H 'Content-Type: application/json' \
  -d "{\"userId\":\"$USER_ID\",\"title\":\"Keep a history record\"}"
```

每次删除后，用以下请求分别观察两个服务，不能只看删除接口的状态码：

```bash
curl -i "http://localhost:8081/api/users/$USER_ID"
curl -i "http://localhost:8081/api/users/$USER_ID?includeDeleted=true"
curl -i "http://localhost:8082/api/todos/user/$USER_ID"
```

## 场景一：有待办时拒绝删除

```bash
curl -i -X DELETE "http://localhost:8081/api/users/$USER_ID"
```

预期返回 **409**，用户和待办均保留。普通接口固定采用此策略；演示接口的 `strategy=restrict` 行为相同。
先调用 `DELETE http://localhost:8082/api/todos/user/$USER_ID` 清理待办，再删除用户，返回 204。
待办服务不可用时返回 503，不应将“查询失败”当成“没有待办”。

**限制：** 检查和删除之间，另一个请求可能已经完成用户校验、正准备写入待办。
因此两边都检查仍不等于原子操作，也没有消除并发窗口。

## 场景二：只删除用户

对新建的一组用户和待办执行：

```bash
curl -i -X DELETE \
  "http://localhost:8081/demo/users/$USER_ID?strategy=unsafe"
```

预期返回 **204**。两个用户查询均返回 404，但待办查询仍有数据：出现了悬空的 `userId`。
跨服务没有数据库外键，也不会自动级联删除。

## 场景三：停用用户，保留历史

```bash
curl -i -X DELETE \
  "http://localhost:8081/demo/users/$USER_ID?strategy=soft"
```

预期返回 **204**：普通用户查询返回 404；历史查询返回 200，且 `deleted` 为 `true`；待办保留。
再次给该用户创建待办返回 404。用户名仍占用，不能用相同用户名新建另一位用户；本周不提供恢复接口。

软删除保留了历史关联，但并不能阻止已通过校验的并发请求继续保存待办。

## 场景四：同步清理两边的数据

```bash
curl -i -X DELETE \
  "http://localhost:8081/demo/users/$USER_ID?strategy=cascade"
```

预期返回 **204**：用户不存在，待办列表为空。
实现顺序是先请求待办服务清理，再删除本地用户，不是跨库外键级联。
批量清理待办可重复调用，重复执行仍返回 204；幂等清理本身不保证整个删除流程原子提交。

## 场景五：远端已提交，本地回滚

```bash
curl -i -X DELETE \
  "http://localhost:8081/demo/users/$USER_ID?strategy=cascade-failure"
```

预期返回 **500**。用户服务清理远端待办后，故意抛出运行时异常：

1. 待办服务完成自己的事务，待办已删除。
2. 用户服务删除本地用户时发生异常，本地事务回滚。
3. 再查询：用户仍存在，但待办列表为空。

观察 [UserService.java](../user-service/src/main/java/com/zjgsu/user/service/UserService.java) 中的 `deleteCascade`。
该方法有 `@Transactional`，但远端事务并不在它的回滚范围内。
这不是正常删除流程的成功结果，而是故意保留的失败窗口。

## 用测试重现难以手动控制的时序

在 `user-service/` 中运行：

```bash
./mvnw -Dtest=UserDeletionTest test
```

| 测试方法 | 验证的情况 |
|----------|------------|
| `aTodoCreatedAfterTheCheckCanSurviveDeletion` | 用受控的检查/写入交错说明：空列表快照之后出现的新待办可能保留 |
| `localRollbackCannotRestoreRemoteTodos` | 本地用户回滚，但模拟的远端清理已提交 |
| `aTimeoutCanOccurAfterRemoteDeletionCompleted` | 模拟远端先完成删除，再发生响应超时；本地用户保留、待办已清空 |
| `unavailableDependencyDoesNotAllowRestrictedDeletion` | 依赖故障时保留用户，不跳过检查 |

这些测试用 H2 验证本地事务，用模拟 HTTP 和独立的状态集合控制远端结果；不是完整的并发或网络故障测试。
前面的 Compose 演示用于观察实际两库提交与回滚。

**结论：** 先决定删除的业务语义。超时不意味着远端未执行，不能盲目重试整个业务流程。
补偿、可靠事件、重试记录等留到后续章节；本周的 HTTP 调用和本地事务不提供这些保证。
