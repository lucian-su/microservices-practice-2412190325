# 汇报部署
使用 docker compose -f compose.report.yaml。旧作业 compose.yaml 保留。新数据库使用新卷，旧数据未迁移。Nacos 复用旧卷，旧部署必须先停止。业务端口由 SERVER_PORT 覆盖 application.yml 默认值；Dockerfile EXPOSE 是元数据，不影响监听。
