# 终端截图索引

全部 PNG 通过真实 Xfce Terminal 窗口截图保存，未使用图像生成、文字绘图、Pillow 或 HTML 仿造终端。代码图显示终端中的真实源文件与行号。运行图显示真实脚本执行结果；03、04为终端重新查看本次保存的原始日志，05为直接查看 Maven Surefire 原始测试报告。

| 文件 | 内容 | 来源 |
|---|---|---|
| 01-feign-code.png | 服务名、Feign接口、HTTP路径 | 真实源码 |
| 02-registration-flow.png | 真实报名201与双实例请求 | 实时E2E运行 |
| 03-load-balancer.png | 同一次运行的八条调用方实例日志 | evidence/02-load-balancer.log |
| 04-failure-recovery.png | 停机503、数量不变、恢复201、写入未知提示 | evidence/e2e-native.log |
| 05-tests.png | 25项Maven测试报告 | evidence/test-reports/*.txt |

课内代码与运行图位于 ../in-class/screenshots/。

实测环境：Linux、Java25、Nacos3.2.4、共享H2 TCP数据库。Compose配置另经静态解析；没有Docker守护进程，不将这些图解释为Docker/MySQL实测。截图没有修改原始像素。
