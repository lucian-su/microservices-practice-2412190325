# Week 12 微服务扩容与故障转移

- 项目：桌游社活动管理与组队平台
- 姓名：施晨煜
- 学号：2412190325

## 一、扩容方案

本次选择具有持久化读写能力的成员服务作为扩容对象。
复用第九周 Gateway 镜像，通过独立 Compose 配置接入桌游平台，
利用 Nacos 服务发现与 Spring Cloud LoadBalancer 实现请求分发。
两个成员服务实例共享 members_db 数据库，
保证不同实例之间的数据一致性。

```mermaid
flowchart TD
    C[客户端] --> G[Gateway 8090]
    G -.服务发现.-> N[Nacos]
    G --> A[Member A]
    G --> B[Member B]
    A -.注册.-> N
    B -.注册.-> N
    A --> D[(MySQL members_db)]
    B --> D
```

## 二、多实例配置

| 组件 | 主机端口 | 容器端口 |
| --- | --- | --- |
| Gateway | 8090 | 8080 |
| Member A | 8091 | 8081 |
| Member B | 8094 | 8081 |
| Nacos API | 8848 | 8848 |
| Nacos Console | 18080 | 8080 |

两个成员实例使用相同镜像 `scy-member:week08`，
通过 `INSTANCE_ID` 区分实例，共享数据库及 Nacos 服务名称。
网关使用 `lb://member-service` 进行动态负载均衡，
保留 JWT 鉴权机制。

启动命令：

```bash
docker compose -f compose.yaml -f compose.week12.yaml up -d --no-build mysql nacos member-service member-service-2 gateway-service
```

配置截图：

![成员服务多实例配置](screenshots/01-member-config.png)

![Nacos 成员服务实例注册](screenshots/02-member-nacos.png)

## 三、扩容验证

所有业务验证请求均通过 Gateway 8090 发出，
通过 `X-Instance-Id` 响应头识别实际处理请求的实例。

原实例容器 ID：

```text
8fe12dfbdc6231fb935c4bc33f19c731c0f9a29598a55f4ad2c3aaf1a2e7c0ec
```

| 验证阶段 | 实验结果 |
| --- | --- |
| 单实例创建 A | ID 21 |
| 双实例扩容 | 两个实例均可处理请求 |
| 停止原实例 | Member B 保持服务 |
| 查询 A | ID 21，member-b |
| 创建并查询 B | ID 22，查询由 member-b 处理 |
| 恢复原实例 | Member A 恢复 |
| 缩容 | 停止 Member B |
| 缩容后查询 A | ID 21，member-a |
| 缩容后查询 B | ID 22，member-a |

扩容验证截图：

![成员服务扩容验证](screenshots/03-member-scaling.png)

故障转移验证截图：

![成员服务故障转移验证](screenshots/04-member-failover.png)

自动化验证脚本：

```bash
bash scripts/scaling-test.sh
```

脚本支持重复执行，使用独立测试会员编号，
设置有限等待次数及失败退出机制，不清空历史业务数据。

最终结果：`ALL SCALING TESTS PASSED`。

## 四、复盘说明

本次实验验证了成员服务横向扩容、负载均衡、
故障转移以及缩容后的数据一致性。

实验中曾遇到 JWT 密钥长度不足导致网关启动失败，
通过生成符合 HS512 要求的 Base64 密钥解决。
停止实例后曾出现 HTTP 500，
增加实例摘除等待时间及连续可用性检查后，
最终完成故障转移验证。

应用实例增加后，数据库连接数量也可能增加。
应用层扩容无法直接解决数据库性能瓶颈，
共享数据库仍然可能成为单点故障。
本次实验未进行高并发压力测试，
也未证明实例切换期间所有请求均无损成功。

运行前需要准备已有服务镜像、项目 `.env` 配置，
以及由至少 64 字节密钥材料进行 Base64 编码得到的 `W12_JWT_SECRET`。
密钥仅保存在本地环境文件中，不提交至 Git。
