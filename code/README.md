# rsp-backend（后端工程）

环境、建库步骤、账号与接口清单见上一层 `../README.md`。

快速开始：
1. 先按 `../README.md` 第三节导入 `../db` 下的 4 个 SQL；
2. 修改 `src/main/resources/application.yml` 的数据库密码；
3. 运行 `com.rsp.RspApplication`，首次启动自动初始化 4 账号 / 60 题 / 12 关。

单元测试：`mvn test`（15 个用例）。