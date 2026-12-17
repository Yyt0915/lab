# 红色征程答题闯关平台

红色故事沉浸式答题闯关平台 · 后端工程 + 前端静态页 + 数据库脚本

---

## 一、目录

```
red-question-platform/
├─ code/          Spring Boot 3 后端工程（含前端静态页，可直接用 IDEA 打开）
├─ db/            数据库脚本（建表、视图、约束、账号、自检、校验、备份恢复）
├─ README.md      本文件
└─ 使用说明.md    上手操作步骤
```

## 二、运行环境

| 项 | 版本 |
|---|---|
| JDK | 17 |
| Maven | 3.9.x |
| MySQL | 8.0.16+（开发时用 9.7 验证） |
| IDE | IntelliJ IDEA |

## 三、初始化数据库（4 步）

```powershell
cd db
$mysql = "C:\Program Files\MySQL\MySQL Server 9.7\bin\mysql.exe"

cmd /c "`"$mysql`" -uroot -p --default-character-set=utf8mb4 < 01_tables_min.sql"
cmd /c "`"$mysql`" -uroot -p --default-character-set=utf8mb4 < 02_views.sql"
cmd /c "`"$mysql`" -uroot -p --default-character-set=utf8mb4 < 03_constraints.sql"
cmd /c "`"$mysql`" -uroot -p --default-character-set=utf8mb4 < 20_permission.sql"
```

- `reset.sql`：清库重建前执行
- `90_check.sql`：自检（应输出 31 表 / 5 视图 / 2 触发器 / 60 题 / 216 选项）
- `validate_q01~q04.sql`：题库关卡质量、判分积分推演、一致性体检、约束拦截校验脚本

## 四、启动后端

1. IDEA 打开 `code/pom.xml`，等依赖下载；
2. 改 `src/main/resources/application.yml` 里的**数据库密码**（默认连 `rsp_app`）；
3. 运行 `com.rsp.RspApplication`。

首次启动 `DataInit` 会自动灌入：

```
4 角色 / 10 权限 / 20 条授权 / 2 班级 / 4 账号
1 故事 / 4 章节 / 12 知识点 / 6 史料
60 道题（单选 36 / 多选 12 / 判断 12）/ 216 个选项
12 个关卡（每关 5 题、每题 20 分、合计 100 分）
6 个徽章 / 12 项系统参数 / 4 个积分账户
```

## 五、账号

**应用账号（登录系统）**

| 用户名 | 密码 | 角色 |
|---|---|---|
| admin | Admin@2026 | 系统管理员 |
| teacher | Teacher@2026 | 内容管理员 |
| player | Player@2026 | 玩家 |
| demo | Demo@2026 | 玩家 |

**数据库账号（连 MySQL）**

| 账号 | 密码 | 权限 |
|---|---|---|
| rsp_admin | RspAdmin@2026 | 本库 ALL |
| rsp_app | RspApp@2026 | SELECT/INSERT/UPDATE/DELETE |
| rsp_read | RspRead@2026 | SELECT |

> 以上均为课程演示口令，正式部署前必须替换。

## 六、接口清单（接口契约）

| 编号 | 方法 | 路径 |
|---|---|---|
| API-01.1 | POST | /api/auth/register |
| API-01.2 | POST | /api/auth/login |
| API-01.3 | POST | /api/auth/logout |
| API-01.4 | GET | /api/auth/me |
| API-01.5 | PUT | /api/auth/profile |
| API-01.6 | PUT | /api/auth/password |
| API-02.1 | GET | /api/stories |
| API-02.2 | GET | /api/stories/{storyId} |
| API-09.1 | GET | /api/admin/users |
| API-09.2 | PUT | /api/admin/users/{id}/status |
| API-09.3 | PUT | /api/admin/users/{id}/roles |
| API-09.4 | PUT | /api/admin/users/{id}/reset-password |
| API-10.1 | GET/POST | /api/admin/stories |
| API-10.2 | PUT | /api/admin/stories/{id} |
| API-10.3 | GET/POST | /api/admin/questions |
| API-10.4 | PUT | /api/admin/questions/{id} |
| API-10.5 | GET/POST | /api/admin/levels |
| API-10.6 | PUT | /api/admin/levels/{id} |
| API-10.7 | GET | /api/admin/audit-logs |

新增（契约未覆盖，页面需要）：`/api/admin/chapters`（4 个）、`/api/admin/assets`（2 个）、`GET /api/admin/questions/{id}`；
`GET /api/admin/stories/{id}`、`GET /api/admin/levels/{id}`（后台详情回显）；
`/api/admin/knowledge-points`（知识点列表/详情/新增/修改/删除）；
`/api/admin/sources`（史料来源列表/详情/新增/修改/删除）。

## 七、单元测试

```powershell
cd code
mvn test
```

15 个用例：JWT 3、响应信封 3、登录链路 5、题目版本 4，全部通过。

## 八、已修复与仍存在的限制

**已修复（本轮）**

1. 故事详情的 `levelCount` 由固定 0 改为查 `level` 表真实计数（每章 3 关、全故事 12 关）；
2. `progressPercent`、`passedLevelCount`、章节 `unlocked` 改为读取 `level_progress` 实时计算：
   - 未登录或未作答时为 0，属正常；
   - 已通过 3 关时显示 25%，第 2 章自动解锁；
3. 管理员关卡列表的 `starRule` 由 JSON 字符串改为 JSON 对象，前端无需二次解析；
4. 故事与章节封面：5 张示意图随代码放在 `src/main/resources/static/covers/`，
   启动时写入 `media_asset` 并绑定到 `story.cover_asset_id` / `chapter.scene_asset_id`，
   接口返回 `/covers/story.png`、`/covers/chapterN.png`（已放行，可直接访问）。
   **不需要现场上传图片**，也不依赖 `uploads/` 目录。

**仍存在的限制**

1. 新增题目的 `sources` 按接口契约只传 ID，`question_source.quote`（引用原文）暂未写入，需契约升版后补齐；
2. 关卡发布/下架沿用 `PUT /api/admin/levels/{id}` 带 `status`，与契约表 10 一致，无独立 publish 接口。
