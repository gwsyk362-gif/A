# 个性化学习助手（毕业设计 / 复试项目）

一个面向计算机课程的学习系统：在 Spring Boot + Vue 3 的业务闭环上，已有练习、个性化组卷、错题、收藏、学习资源和数据看板；在此基础上加入了 **AI 错题诊断**。

项目的 AI 定位是 **应用层 AI 增强**：后端调用兼容 OpenAI 协议的模型，生成结构化的错因分析、正确思路、关键知识点和记忆提示。它不参与判分，不直接更新 Elo / SM-2，也不自动写回正式题库。项目不是大模型推理服务、RAG 或 Agent 项目。

> 当前状态（2026-12-29）：前后端可构建运行；AI 诊断的后端、缓存、回退和前端面板已完成，并用本地 OpenAI 兼容测试桩验证了成功、缓存命中、格式错误、HTTP 失败和超时五种路径。**已在本地配置真实 DeepSeek Key 完成首次在线调用（`deepseek-chat`，`ques_id=3`，答错选 C），四段内容正常生成并命中缓存；但真实样本仅 1 条，尚未完成连续自用和真实案例评估。**

## 1. 功能与技术栈

- 后端：Spring Boot 3.2、MyBatis-Plus、MySQL 8.4、JDK 17。
- 前端：Vue 3、Vite 8、Element Plus、Pinia、ECharts、Axios。
- 已有业务：登录、用户/管理员角色、题库/文章/视频管理、练习、个性化组卷、考试、收藏、错题历史、学习资源、视频进度、管理员数据看板。
- 新增能力：AI 错题诊断、MySQL 缓存、失败回退；演示数据与个人试用数据分库；mock 写入接口默认关闭。

## 2. 系统结构

```mermaid
flowchart LR
    U[浏览器 Vue 3] -->|HTTP JSON| C[Spring Boot REST]
    C --> P[练习与判分链路]
    P --> R[推荐与学习状态]
    R --> E[Elo]
    R --> S[SM-2]
    R --> Z[ZPD / 个性化组卷]
    R --> CF[Pearson 协同过滤]
    C --> A[AI 错题诊断服务]
    A -->|查询缓存| DB[(MySQL)]
    A -->|仅错题且显式点击| L[OpenAI 兼容模型接口]
    L -->|四项结构校验| A
    A -->|格式合法才缓存| DB
    A -->|超时 / 异常 / 格式错误| F[回退：题库原解析]
    E --> DB
    S --> DB
```

关键边界：

```text
答题提交：PracticeRecordController -> PracticeRecordService -> 写记录 -> Elo -> SM-2
AI 诊断：POST /api/ai/wrong-question -> 读取题目/错答/学习状态 -> 调模型 -> 缓存
```

AI 诊断不在这条判分链路上，也不会触发 `saveRecordsAndUpdateScore`。

## 3. 已有算法（按当前代码）

### 3.1 Elo

`PracticeRecordServiceimpl` 保存答题记录时，在事务里更新用户科目能力和题目难度。

- 用户期望胜率：`1 / (1 + 10^((题目分 - 用户分)/400))`。
- 用户更新：`K = 32`，`newUser = round(user + K * (实际结果 - 期望胜率))`。
- 题目难度也按相反方向更新，并四舍五入为整数后写回题目表。
- 不存在某科目分数时，以 1500 初始化用户能力；题目缺失难度时以 1500 处理。

### 3.2 SM-2

`UserMemoryStateServiceimpl` 维护 `repetitions`、`interval_days`、`easiness_factor`、`next_review_time`。

- 答对取质量分 5，答错取质量分 1。
- 答对时：首次间隔 1 天，第二次 6 天，之后按当前 EF 放大。
- 答错时：连续次数归零、间隔回到 1 天，并按公式降低 EF，最低 1.3。

### 3.3 ZPD 与个性化组卷

- 组卷：按科目取题，按 `|题目 Elo - 用户科目 Elo|` 从小到大取 `3 * count` 个候选，随机打乱后返回 `count` 个。
- 推荐中的 ZPD 分：以当前 Elo 推算预期胜率，再和用户目标胜率比较，得到 `1 - |预期胜率 - 目标胜率|`。
- 新用户目标胜率为 0.65；有历史时，最近最多 20 条不同题目的正确率会映射到 `[0.25, 0.80]` 的目标胜率区间。

### 3.4 Pearson 协同过滤

用户对某题的评分只有 5（答对）或 1（答错）；只使用共同做过的题，共同题少于 5 道时相似度直接记为 0。候选题的协同过滤分是“正相似用户对该题评分的相似度加权平均”。

### 3.5 推荐融合

当前代码的排序分为：

```text
0.40 * ZPD + 0.30 * CF + 0.30 * memory
+ random() * 0.05
+ (questionId % 100) * 0.0001
```

其中 `memory` 主要来自 SM-2 的到期时间：已到期越久分数越高，未到期则按时间衰减。代码中的 `memory` **没有直接使用 repetitions / EF**，这是后续可改进点，不应在面试中说成“使用了完整 SM-2 特征”。

## 4. AI 错题诊断

接口：`POST /api/ai/wrong-question`

请求：

```json
{
  "userId": 2,
  "quesId": 3,
  "userAnswer": "A"
}
```

流程：

1. 校验用户、题目和选项字母；只接受“作答错误”的请求。
2. 后端取题干、选项、标准答案、原解析、知识点、用户该科 Elo、该题 SM-2 状态。
3. 以环境变量配置的地址调用 DeepSeek / 通义等 OpenAI 兼容 `chat/completions` 接口。
4. 要求模型只输出四个字符串字段：`errorReason`、`correctApproach`、`keyKnowledge`、`memoryTip`。
5. 对返回结果做 JSON 与字段级校验；题目内容变化时通过题目哈希让旧缓存失效。
6. 成功结果写入 `ai_diagnosis_cache`；未配置、超时、HTTP 异常或格式错误时返回 `fallback=true` 和题库原解析。

安全与边界：

- API Key 只在后端环境变量中，前端只访问自己的后端。
- 提示词明确禁止模型改判、修改标准答案、编造出处，并把题目文本当作待分析数据。
- AI 不参与判分、不写 `practice_records`、不更新 `user_score` / `user_memory_states`，也不直接写题库。
- 发送给模型的是题目与匿名化的学习状态，不发送用户名、密码或登录信息。
- 默认 `AI_ENABLED=false`，没有密钥时自动走原解析回退。

### 环境变量

| 变量 | 说明 | 示例 |
| --- | --- | --- |
| `DB_USERNAME` | MySQL 用户名 | `root` |
| `DB_PASSWORD` | MySQL 密码 | 本地设置，不入库、不入 Git |
| `DB_URL` | JDBC 地址，可切换演示库/试用库；本地非 SSL 下需带 `allowPublicKeyRetrieval=true` | `jdbc:mysql://localhost:3306/recommender?...&useSSL=false&allowPublicKeyRetrieval=true` |
| `CORS_ALLOWED_ORIGINS` | 允许的前端源，多个用逗号分隔 | `http://localhost:15173` |
| `APP_DATA_MODE` | 页面数据模式标识；不设置时为 `unknown` | 演示库 `demo`，个人试用库 `trial` |
| `MOCK_ENABLED` | 是否注册 mock 写入接口，默认 `false` | 仅隔离演示库临时用 `true` |
| `AI_ENABLED` | 是否启用 AI 调用，默认 `false` | `true` |
| `AI_API_URL` | OpenAI 兼容完整接口地址 | DeepSeek：`https://api.deepseek.com/chat/completions`；通义：`https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions` |
| `AI_MODEL` | 模型名 | `deepseek-chat` / `qwen-plus` |
| `AI_API_KEY` | 模型密钥，只在后端环境变量中设置 | 不要写进对话、文档或仓库 |
| `AI_TIMEOUT_SECONDS` | 模型请求超时，默认 20 秒 | `20` |

前端变量只用于定位后端，不含密钥：

```text
VITE_API_BASE_URL=http://localhost:18080
VITE_API_PROXY_TARGET=http://localhost:18080
```

前端需要在**启动开发服务器前**设置；修改后需要重启 Vite。

## 5. 本地运行

环境：JDK 17、Maven 3.9+、Node.js 20.19+ 或 22.12+、MySQL 8.4、已准备好的数据库。

### 5.1 后端

先执行 `database/migrations/20261229_ai_diagnosis_cache.sql`，再在 `backend` 目录设置环境变量后启动：

```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "你的本地数据库密码"
$env:DB_URL = "jdbc:mysql://localhost:3306/recommender?serverTimezone=GMT%2B8&useSSL=false&allowPublicKeyRetrieval=true"
$env:APP_DATA_MODE = "demo"
$env:JAVA_HOME = "D:\JAVA\jdk17"
$mvn = "D:\JAVA\IntelliJ IDEA Community Edition 2024.3.1.1\plugins\maven\lib\maven3\bin\mvn.cmd"
& $mvn -B -DskipTests package
java -jar target/A-1.0-SNAPSHOT.jar --server.port=18080
```

如果 8080 上已有旧服务，不要直接覆盖它；用独立端口和独立数据库验证即可。`mvn` 的路径按本机安装位置替换。

### 5.2 前端

```powershell
cd frontend
npm install
$env:VITE_API_BASE_URL = "http://localhost:18080"
npm run dev -- --port 15173
```

后端启动时，`CORS_ALLOWED_ORIGINS` 需要包含 `http://localhost:15173`（或你的实际前端源）。

### 5.2.1 题库结构校验

后端启动后，可以运行只读校验脚本（使用与前端相同的选项拆分规则，检查题数、科目分布、知识点、选项、答案、解析、重复题干和测试占位题）：

```powershell
node scripts/validate-question-bank.mjs http://localhost:18080
```

期望输出以 `PASS` 开头；失败会指出具体 `ques_id` 和原因。

### 5.3 个人试用库

`recommender_trial` 只保留静态学习内容（3 个科目、115 道校对后题目、文章和视频）和两个本地试用账号；不含 mock 答题、登录日志、Elo、SM-2、收藏或进度。两个账号分别是管理员和普通用户，凭据保存在项目外的本地备份目录，**不要提交或外传**。

切换试用库只需改 `DB_URL`，不要改代码：

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/recommender_trial?serverTimezone=GMT%2B8&useSSL=false&allowPublicKeyRetrieval=true"
$env:APP_DATA_MODE = "trial"
$env:CORS_ALLOWED_ORIGINS = "http://localhost:15174"
```

演示时才启用 mock，并且只在隔离的演示库开启：

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/recommender?serverTimezone=GMT%2B8&useSSL=false&allowPublicKeyRetrieval=true"
$env:APP_DATA_MODE = "demo"
$env:MOCK_ENABLED = "true"
$env:CORS_ALLOWED_ORIGINS = "http://localhost:15173"
```

### 5.4 启用真实 AI

在保持 `AI_ENABLED=true` 的前提下，设置 `AI_API_URL`、`AI_MODEL`、`AI_API_KEY`。模型密钥只通过环境变量注入；测试前先确认模型供应商的接口地址和模型名。模型接口路径、模型名或提示词版本变化时，要同步更新 `app.ai.prompt-version` 或缓存键策略，避免返回旧解释。

## 6. 数据来源与局限性（必须如实说明）

### 6.1 演示库数据是 mock

- `recommender` 是演示库：3 个科目、115 道校对后题目、19 个知识点、8 篇文章、18 个视频（已清理标题为 `test` 的占位上传）。
- 13 个用户 = 12 个模拟普通用户 + 1 个管理员。
- `practice_records` 有 2,435 条，其中 **2,400 条**的 `rec_user_answer` 明确为“模拟系统自动答题”。其余 35 条不能自动推定为真实学习数据。
- `user_memory_states` 有 798 条，`user_subject_scores` 有 36 条，登录日志 2,035 条；它们是模拟事件经过真实 Elo/SM-2 业务代码后的状态。
- 模拟入口是 `MockTrainingController` 与 `MockLoginController`：随机选用户/题目，按虚拟能力 `N(1500, 200)` 与 logistic 概率生成对错，最后调用真实业务代码。默认两个接口现在不会注册。

**这些数据只能用于联调、界面演示和压力测试，不能用来声称真实用户推荐效果、学习提升或 AI 诊断准确率。**

### 6.2 单用户试用与公开数据

目前没有真实同学试用样本；后续由项目作者本人作为唯一真实使用者做 1～2 周单用户自我试用，记录真实错题和 AI 失败案例。它只能验证闭环和发现错误，不能当作普遍效果证据。公开数据集实验是可选项，不是主线。

### 6.3 题库校对

已按科目逐题检查 34 道 C++、31 道数据库和 50 道数据结构题，完成一轮 AI 辅助初校，并执行 26 道题的数据修正：修正答案、消除多解/错字/格式问题，把 `ques_id=114`、`115` 两道占位测试题替换为正式题，并把完全重复的 `ques_id=57`、`78` 替换为不同的树主题题。详细依据见 [题库校对说明](docs/question-review.md)，修正记录见 [第一批修正 SQL](database/data-fixes/20261229_question_corrections.sql) 和 [去重修正 SQL](database/data-fixes/20261229_question_uniqueness_fixes.sql)。

题库来源应如实表述为：**老师提供 + AI 辅助检索/起草 + 人工校对**。当前这轮是 AI 辅助初校，4 道替换题（`57`、`78`、`114`、`115`）和部分措辞仍需作者本人最终复核；不能把它说成“全部由人工从零校对”。仍有一个语义相近组（`37/71`），已记录，建议在自用阶段继续调整。

### 6.4 已知限制

- **推荐效果**：mock 数据的协同过滤部分没有真实学习意义；基于用户的历史记录未按最近一次作答去重，重复刷题会放大该用户的影响；样本小，冷启动和相似度门槛会明显影响结果。
- **SM-2**：融合推荐只用到了到期时间，没有直接使用 repetitions / EF；排序还含随机扰动，同一条件下排序可能变化。
- **AI 效果**：工程路径已用本地测试桩验证；真实 DeepSeek 在线调用目前只有 1 条记录（`ques_id=3`，2026-12-29 22:56，模型 `deepseek-chat`），输出四段结构、与题库标准答案一致，尚无失败样本，更没有人肉标注意义上的“诊断准确率”。后续自用再补充样本和失败案例。
- **AI 成本与并发**：未做调用频率限制、并发去重外的重试控制；只适合本地演示和单用户试用，不建议直接公网开放。
- **账号安全**：当前已有体系使用明文密码列，未有完整 JWT/会话与细粒度鉴权；这是原有设计的限制，公网部署前应改造。
- **题库质量**：4 道替换题与部分修订仍需本人确认；`ques_id=37/71` 语义相近但不再有完全重复题。

## 7. 验证记录（2026-12-29）

- 后端：JDK 17 下 88 个主代码 Java 文件编译通过并成功打 JAR；`/actuator/health` 为 UP。
- 自动化测试：`mvn test` 共 15 个用例全部通过（AI 响应解析 8 个、服务层 4 个、数据模式接口 3 个）。
- 前端单元测试：`npm run test:unit` 共 7 个用例全部通过（选项标记边界、中文引号、逗号分隔、多行选项等）。
- 前端：`npm run build` 成功；生产包生成成功。
- 运行联通：新工作区后端 18080、前端 15173 已实际启动；`/generatePersonalized` 返回 200，`/subjects` 返回 200。
- mock：默认 `/api/mock/run`、`/api/mock/login` 均返回 404；显式才可开启。
- AI 工程路径：本地测试桩（`scripts/ai-stub.mjs`，用 `valid/invalid/error/slow` 四种模式）下成功、缓存命中 200；非 JSON、HTTP 500、2 秒超时均回退到题库原解析；正确选项返回 400。
- 题库结构：`node scripts/validate-question-bank.mjs http://localhost:18080` 通过，115 题按前端真实规则都能拆成 A-D 四项。
- 数据模式标识：后端 `/api/meta/data-mode` 在 `demo`、`trial`、未设置三种情况下给出明确文案；用户与管理员页头都显示徽标，未设置时显示“数据模式未标注”，不会默认冒充试用库。
- 浏览器端到端：试用账号登录、练习答错、点击“AI 错题诊断”、四段结果渲染均成功。测试记录、缓存、登录日志和题目分数已清理，试用库恢复为干净状态。
- 真实 AI 在线调用：2026-12-29 22:56 在试用库中用真实 DeepSeek Key 对 `ques_id=3`（用户错答 C、标准答案 D）生成诊断成功，`ai_diagnosis_cache.cache_id=3`，`model=deepseek-chat`，四段字段均非空；再次调用同一参数返回 `cached=true`、`fallback=false`。该条为真实自用样本，已记入 AI 抽检模板第 1 行。

## 8. 文档

- [题库校对说明](docs/question-review.md)
- [演示流程](docs/demo-script.md)
- [复试问答准备](docs/defense-qa.md)
- [数据库：演示库与试用库](docs/database.md)
- [14 天单用户自用计划](docs/self-use-plan.md)
- [每日自用记录模板](docs/templates/self-use-daily-log.csv)
- [AI 输出抽检模板](docs/templates/ai-output-review-log.csv)

## 9. 目录

```text
backend/    Spring Boot 后端（controller / service / mapper / entity）
frontend/   Vue 3 + Vite 前端
database/   AI 缓存迁移、题库修正 SQL
docs/       校对、演示、复试问答、数据库说明
```
