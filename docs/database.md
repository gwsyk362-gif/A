# 数据库与数据隔离说明

## 1. 三个数据库角色

| 数据库 | 用途 | 内容 |
| --- | --- | --- |
| `recommender` | 演示库 | 静态内容 + mock 用户、答题、登录、Elo、SM-2 状态 |
| `recommender_trial` | 个人试用库 | 只含静态内容和两个本地试用账号 |
| MySQL 系统库 | — | 不参与本项目的业务逻辑 |

实际表名与某些口头描述可能不同：

- 答题记录表是 `practice_records`，不是 `rec_user_answer`。
- SM-2 状态表是 `user_memory_states`。
- 用户科目 Elo 表是 `user_subject_scores`。
- AI 缓存表是 `ai_diagnosis_cache`，由迁移脚本创建。

## 2. 数据量（2026-12-29 校验）

### 演示库 `recommender`

| 表 | 行数 | 说明 |
| --- | ---: | --- |
| `subjects` | 3 | C++、数据库原理、数据结构 |
| `questions` | 115 | 校对后；19 个知识点；解析全部非空 |
| `text_resources` | 8 | 文章 |
| `video_resources` | 18 | 视频（已清理标题为 `test` 的测试上传） |
| `users` | 13 | 12 个模拟普通用户 + 1 个管理员 |
| `practice_records` | 2,435 | 其中 2,400 条的答案是“模拟系统自动答题” |
| `login_logs` | 2,035 | 含批量生成的模拟登录 |
| `user_memory_states` | 798 | 模拟事件经过真实 SM-2 代码后的状态 |
| `user_subject_scores` | 36 | 模拟事件经过真实 Elo 代码后的状态 |
| `favorites_questions` | 9 | — |
| `reading_history` | 16 | — |
| `video_progress` | 15 | — |
| `ai_diagnosis_cache` | 0 | 当前未保留测试缓存 |

`practice_records` 的 2,435 条里，2,400 条可以确认来自 mock；其余 35 条缺少足够来源信息，不能自动认定为真实学习者数据。

### 试用库 `recommender_trial`

| 项目 | 数量 |
| --- | ---: |
| 科目 | 3 |
| 题目 | 115（与演示库题目检查值一致） |
| 文章 | 8 |
| 视频 | 18 |
| 用户 | 2（本地管理员 + 本地普通用户） |
| 答题记录 | 0 |
| 登录日志 | 0 |
| SM-2 状态 | 0 |
| 用户科目 Elo | 0 |
| 收藏 / 阅读 / 视频进度 | 0 |
| AI 缓存 | 0 |

试用库的 `text_resources.author_id` 指向试用库自己的管理员，不引用演示库用户。

## 3. mock 生成逻辑

- `MockTrainingController` 的 `GET /api/mock/run` 默认循环 600 次，随机选普通用户和题目。
- 每轮用 `N(1500, 200)` 生成虚拟能力，再以 logistic 概率决定对错，最后调用真实的 `saveRecordsAndUpdateScore`，所以状态是“模拟事件 + 真实 Elo/SM-2”。
- 训练记录固定写入 `模拟系统自动答题`，便于审计。
- `MockLoginController` 的 `GET /api/mock/login` 批量生成登录日志。
- 两个接口现在都用 `@ConditionalOnProperty(prefix="app.mock", name="enabled", havingValue="true")` 保护，默认参数 `MOCK_ENABLED=false` 时不注册，访问返回 404。
- 即使临时开启，也只能指向演示库，绝不能指向个人试用库。

## 4. 备份与本地凭据

本次操作新建的备份位于项目外：

- 原始数据库完整备份：`D:\JAVA\javap\db-backups-20261229\recommender-original-20261229.sql`
- 原表结构：`D:\JAVA\javap\db-backups-20261229\recommender-schema-20261229.sql`
- 静态内容导出：`D:\JAVA\javap\db-backups-20261229\recommender-content-20261229.sql`
- 题库修正对照：`D:\JAVA\javap\db-backups-20261229\question-corrections-20261229.json`
- 试用账号（仅本机，**不要提交**）：`D:\JAVA\javap\db-backups-20261229\trial-accounts-LOCAL-ONLY.txt`
- 原工作区备份仍保留在 `E:\Document\deepseek-harness\default-workspace\`，未修改。

试用账号：

- 管理员：`90000000`，角色 `admin`，用户 ID 为 889。
- 普通用户：`90000001`，角色 `user`，用户 ID 为 890。
- 密码只在上面的本地凭据文件中；README 与仓库不包含密码。

## 5. 初始化与迁移

新库的 AI 缓存表由以下脚本创建，可重复执行：

```powershell
mysql -u root -p recommender < database/migrations/20261229_ai_diagnosis_cache.sql
mysql -u root -p recommender_trial < database/migrations/20261229_ai_diagnosis_cache.sql
```

题库修正脚本执行前必须先备份：

```powershell
mysql -u root -p recommender < database/data-fixes/20261229_question_corrections.sql
mysql -u root -p recommender_trial < database/data-fixes/20261229_question_corrections.sql
```

Windows PowerShell 不支持 `<` 重定向时，可以使用：

```powershell
Get-Content -Raw database/migrations/20261229_ai_diagnosis_cache.sql |
  mysql -u root -p recommender
```

或者使用 MySQL 客户端连接后执行 `SOURCE`。执行前确认当前数据库，尤其是不要对原工作区数据库做未经备份的修改。

JDBC 本地连接注意：MySQL 8.4 默认可能使用 `caching_sha2_password`；在 `useSSL=false` 的本地开发连接下，Connector/J 需要 `allowPublicKeyRetrieval=true`，否则会在认证时抛出 `Public Key Retrieval is not allowed`。该参数只适用于本地开发；生产环境应使用合适的 TLS 配置。

## 6. 使用边界

- 演示库用于界面展示和联调，不能当成真实学习样本。
- 个人试用库只让作者本人真实做题，保留真实答题记录、SM-2/Elo 变化和 AI 诊断记录。
- AI 请求只增加 `ai_diagnosis_cache` 的行；答题、判分和状态更新仍只由原业务链路完成。
- 对外报告数据时，写清楚“mock 演示库”和“单用户试用库”的区别，不混用统计。
- 启动时用 `APP_DATA_MODE=demo` 或 `APP_DATA_MODE=trial` 显式声明数据模式；页面页头会显示对应徽标，未设置时显示“数据模式未标注”。这个徽标是界面提示，不能替代真实的数据库隔离。
