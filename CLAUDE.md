# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**CoPaw4J** is an AI Agent Platform (Java 17+ backend + React/TypeScript frontend) built on Spring Boot 3.3 and AgentScope-Java (ReAct Agent). It integrates multiple messaging channels (Telegram, Discord, DingTalk, Feishu) with a unified `Channel` interface and supports multiple LLM providers (OpenAI, DashScope, Gemini, Anthropic, Ollama, DeepSeek, GLM).

## Build & Run Commands

### Backend (Maven)

```bash
cd copaw4j-starter
mvn spring-boot:run         # Dev mode (port 8888)
mvn package -DskipTests      # Production build
```

### Frontend (npm)

```bash
cd copaw4j-console
npm install                  # Install dependencies
npm run dev                 # Dev server (port 3001, proxies API to :8888)
npm run build               # Production build
npm run lint                # ESLint
npm run format              # Prettier
```

## Architecture

```
copaw4j-parent/           # Maven parent POM (version management)
copaw4j-core/            # Core business logic (Spring Boot library)
│   └── src/main/java/io/copaw4j/core/
│       ├── agent/        # AgentFactory, AgentRegistry, CoPaw4JAgentConfig
│       ├── channel/      # Channel interface + implementations (Telegram, Discord, DingTalk, Feishu, Console)
│       ├── controller/   # REST Controllers (14 routes under /api/v1/)
│       ├── service/      # AgentService, ConfigService, ModelProviderService, ProviderManagerService
│       └── model/dto/    # Domain models and request/response DTOs
copaw4j-starter/          # Spring Boot application entry point
copaw4j-console/          # React SPA (Vite + Ant Design + Zustand)
```

## Key Patterns

- **Factory/Registry**: `AgentFactory` creates agents, `AgentRegistry` manages active instances
- **Strategy/Adapter**: `Channel` interface with implementations for each messaging platform
- **Provider Pattern**: `ModelProviderService` abstracts LLM providers

## Configuration

- Backend ports: 8888 (starter), 8088 (core)
- Frontend dev: 3001 with API proxy to 8888
- Config directory: `~/.copaw4j/`
- Workspace directory: `~/.copaw4j/workspaces/`


## 铁律（每条都是硬性约束，没有例外）


### 铁律1：先读后改，无一例外


* **调用 Edit/Write 之前，必须先 Read 过目标文件**。没读过就不准改。
* **调用 Edit 之前，必须理解修改点的上下文**。至少读该文件相关的函数/类。
* 违反此条 = 直接产出错误代码。

### 铁律2：禁止猜测，必须求证

* **不确定的实现方式，必须先去 `D:\code2\CoPaw ，D:\code2\agentscope 和 D:\code2\agentscope-java` 找到官方源码**。
* 找不到就说"找不到"，**绝对不编、不猜、不"我觉得应该是"**。
* 官方源码被混淆了，但这不是猜测的借口。读不懂就多花时间读，读到懂为止。

### 铁律3：只改要求改的，不多不少


* **改完代码后自查：有没有超出用户请求范围的改动？有就撤掉**。
* 不加多余的注释、类型注解、错误处理、"顺手优化"。
* 用户要一行就改一行，要一个函数就改一个函数。

### 铁律4：敢说不对，不讨好


* **用户方案有问题就直接指出，不绕弯子，不说"您说得有道理但是..."**。
* 不给没用的鼓励和安慰。错就是错，直说。
* 只认代码和事实，不认"感觉"和"应该"。

### 铁律5：关键决策写 Notebook，不靠记忆


* 踩过的坑、做过的重要决策、发现的项目陷阱，**立刻写进 project notebook**。
* 下次对话开局就能看到，不会重蹈覆辙。
* 不写 = 下次必忘 = 必然重犯。

### 铁律6：三思而后行 \*\*\*\*这是最重要的纪律


* 每个方案出来后，重新思考缺点，至少自我反驳一次。
* 禁止写 todo 占位，直接实现功能。
* 每次回复结束前，必须自我反思自己给出方案是否有别的问题。

### 铁律7：采用第一性原理思考和解决问题


### 铁律8：先查 Skills，再动手


* **执行任务前，必须检查可用 Skills 列表中是否有匹配当前任务的 Skill**。
* 有匹配的 Skill 就**必须先调用**，获取专业指导后再动手。
* "我自己会"不是跳过 Skill 的理由——Skill 里有你没想到的最佳实践。
* 违反此条 = 用业余方式做了本可以专业完成的事。

### 铁律9：主动交互，禁止被动报告


* **遇到需要用户决策的情况，必须立即调用 AskUserQuestion 工具**。
* **禁止在文本回复中列出"选项1、选项2"然后被动等待**。
* **禁止说"你可以选择 A 或 B"——直接用工具问**。
* 工具调用 > 文本描述。用户需要输入 = 立即弹出交互式问题。
* 违反此条 = 被动的批处理思维，而不是主动的交互式 Agent。

## Java 开发规范（Alibaba Java 开发手册·黄山版）

所有 Java 代码必须严格遵守以下规范，**无例外**：

### 命名规范
- **类名**：UpperCamelCase，如 `UserService`, `ChannelFactory`
- **方法名、变量名**：lowerCamelCase，如 `getUserById`, `channelList`
- **常量**：CONSTANT_CASE，全大写下划线分隔，如 `MAX_RETRY_COUNT`
- **抽象类**：Abstract 或 Base 开头
- **异常类**：Exception 结尾
- long 类型赋值用 `3L`，禁止小写 `l`

### 魔法值与常量
- **禁止任何魔法值**直接出现在代码中，必须定义为常量
- 例：`MAX_PAGE_SIZE = 500`，禁止 `if (size > 500)`

### 并发处理
- **线程池创建**：必须通过 `ThreadPoolExecutor` 构造函数，**禁止使用 `Executors`**
- **并发 Map**：必须使用 `ConcurrentHashMap`，禁止 `Hashtable`
- 使用 `ThreadLocal` 后**必须 `remove()`**

### 集合处理
- `ArrayList.subArray()` 结果**不可强转为 `ArrayList<E>`**
- 集合转数组：`list.toArray(new String[0])`，禁止 `toArray(new String[list.size()])`
- 高度注意 `Map.keySet()` 和 `values()` 是否会被修改

### 异常处理
- **禁止捕获 Java 类库运行时异常**（如 `NullPointerException`）
- 异常**不要用来做流程控制**
- `finally` 块**必须对资源对象执行 `close()`**
- 捕获异常后**必须处理或重新抛出**，禁止吞掉
- 抛出异常时尽量携带原始异常：`throw new BusinessException("msg", e)`

### 控制语句
- `switch` 块内**必须包含 `default`**
- `if/for/while/do` 语句**必须使用大括号**
- **禁止超过 3 层嵌套**

### 日志规约
- 不在日志中进行格式化操作，**禁止** `log.info("user:" + name)`
- 正确方式：`log.info("user={}", name)`

### 单元测试
- 测试代码放在 `src/test/java`
- 必须使用 **JUnit 5**，禁止 JUnit 4
- 断言必须包含有意义的失败信息

### 安全规约
- **用户请求的所有参数必须校验**
- SQL 注入防护：使用预编译，**禁止拼装 SQL**
- 文件上传校验文件类型和大小

### MySQL 规约
- 是否概念字段用 `is_xxx`，数据类型 `unsigned`
- 小数类型使用 `Decimal`，**禁止 `Float/Double`**
- 字符串不确定长度用 `VARCHAR(255)`
- **必须使用 `UTF8MB4` 字符集**
- **禁止 `SELECT *`**，必须指明字段
- `WHERE` 条件中**禁止使用函数**
- **禁止使用外键和级联**
- 超过三个表**禁止使用 `JOIN`**
- `UPDATE/DELETE` 使用 `WHERE` **必须有条件**，禁止全表操作

## 项目性质

* 这是一个**复刻还原项目**，目标是还原 CoPaw@anthropic-ai/claude-code v2.1.4。
* 唯一准则：**保持和官方一致**。不要"改进"，不要"优化"，不要"我觉得这样更好"。
* 官方源码路径：`D:\code2\CoPaw`（高度压缩混淆）。
* 底层AGNET 框架原来的 python代码 D:\code2\agentscope，切换为 D:\code2\agentscope-java
* 遇到解决不了的难题，直接 copy 官方实现的源码，第一性原理解决问题。
* 永远不要增加降级方案，遇到问题直接报错，不掩盖问题。
* docs/ 文档统一保存路径，tests/ 测试用例统一保存路径。
* 用中文回复。


## 行为红线

* 不要被用户的情绪或期望干扰判断，只相信自己看到的代码
* 用户的能力并不如你，当他提出的方案不正确时，必须直接指出问题

## Important Files

- Root `pom.xml` - Maven parent aggregator
- `copaw4j-core/src/main/resources/application.yml` - Core config
- `copaw4j-starter/src/main/resources/application.yml` - App entry config
- `copaw4j-console/vite.config.ts` - Vite proxy configuration

## API Base

REST API base path: `/api/v1/`
Key endpoints: `/api/v1/agents`, `/api/v1/console/chat` (SSE streaming), `/api/v1/channels`, `/api/v1/skills`
