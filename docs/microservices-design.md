# 桌游社系统：微服务拆分设计

## 从单体到服务

保留 monolith/ 的 Week04/05 版本；在 services/ 新建三个独立 Spring Boot 工程。按业务能力拆分，不按 Controller / Service / Repository 技术层拆分。

| 单体能力 | 服务 | 端口 | 数据库/账号 | 拥有的表 |
|---|---|---|---|---|
| 报名时填写的成员编号与姓名 | member-service | 8091 | members_db / member_app | members |
| 活动发布、查询和名额规则 | activity-service | 8092 | activities_db / activity_app | activities、reservations |
| 报名记录、重复报名检查 | registration-service | 8093 | registrations_db / registration_app | registrations |

单体此前没有独立成员实体，本周把报名表中的成员信息提升为独立成员资源；新服务数据库是新的演进版本，不自动搬迁旧数据。活动名额统一由 activity-service 预留并检查容量，避免多个调用者各自统计人数。

三个服务使用一个 MySQL 8.4.11 实例中的三个独立库和账号，每个账号只有本库权限。共享实例是本地资源折中，不代表共享数据访问权。注册表保存 memberId、activityId、reservationId 等逻辑关联，没有跨库外键。reservations 到 activities 的外键在同一个服务内，允许保留。

## 调用与边界

```mermaid
flowchart TD
    C[客户端] --> M[成员服务 8091]
    C --> A[活动服务 8092]
    C --> R[报名服务 8093]
    R -->|HTTP 校验成员| M
    R -->|HTTP 预留名额| A
    M --> MD[(members_db)]
    A --> AD[(activities_db)]
    R --> RD[(registrations_db)]
```

报名服务使用 DiscoveryClient 动态发现 member-service 和 activity-service 的实例，再通过 RestTemplate 调用；连接超时 2000ms、读取超时 3000ms 均支持环境变量覆盖。

成功流程：创建成员 → 创建活动 → POST /api/registrations → HTTP 查询成员 → HTTP 调用活动名额预留接口 → 写入本地报名表。返回 201 后查询报名及活动，确认本地有报名、远端 reserved 增加。

错误处理：成员或活动不存在返回 404；重复报名、活动已开始或名额已满返回 409；依赖服务不可用或调用超时返回 503。在依赖校验失败时，不继续插入本地报名记录。实际失败测试比较报名列表与活动名额，确保未变更。

## 一致性窗口

registration-service 的 @Transactional 只覆盖 registrations_db。activity-service 预留名额成功提交后，报名服务可能因数据库异常、进程退出等原因未完成本地写入，出现“远端成功、本地失败”。本地回滚不能撤销远端预留。网络超时还可能意味着请求已在远端提交，但响应丢失。

预留接口以 activityId:memberId 作为请求键，活动行加锁，并为 (activity_id, request_key) 设置唯一约束；同一请求重试不会重复占名额。这缓解重试问题，但并不提供跨服务原子事务、自动补偿、过期释放或一般故障恢复保证；本周不实现这些机制。需要人工核对异常预留，后续可增加状态机、补偿或消息方案。

本周只验证顺序流程和基本失败处理。接口用于课程演示，尚未增加认证授权，不作为公网生产服务。


## Week 07：服务注册与发现

三个业务服务分别以 `member-service`、`activity-service`、`registration-service` 注册到 Nacos 的 `BOARDGAME_GROUP`。三个服务使用相同注册中心、默认命名空间和分组；Nacos 只维护实例信息，不代理业务请求。

`registration-service` 通过 Spring Cloud `DiscoveryClient` 在每次跨服务操作时获取当前实例列表，再由 `RestTemplate` 访问实例 URI。成员校验调用 `GET /api/members/{id}`，活动名额预留调用 `POST /api/activities/{id}/reservations`。服务发现只改变寻址方式，原有接口、数据归属、请求超时和失败处理保持不变。

实例列表为空或网络调用失败返回 503；成员或活动资源不存在保留 404；名额已满或业务冲突保留 409。Nacos 注册连接健康不等于应用业务健康，Actuator 状态也不会默认反向触发 Nacos 摘除。完整部署、验证和证据见 `docs/homework/week-07/index.md`。
