# CoPaw4J

基于 Spring Boot 3.3 和 AgentScope-Java (ReAct Agent) 的 AI Agent 平台。

[English](./README.md) | [中文](./READMEzh.md)

## 功能特性

- **多渠道消息**: Telegram、Discord、钉钉、飞书、控制台
- **多 LLM Provider**: OpenAI、DashScope、Gemini、Anthropic、Ollama、DeepSeek、GLM
- **Skill 系统**: 可扩展的 Agent 技能框架
- **定时任务**: Cron 任务调度
- **MCP 支持**: Model Context Protocol 客户端
- **SSE 流式响应**: 实时流式对话

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端 | Spring Boot 3.3, Java 17+ |
| Agent 引擎 | AgentScope-Java (ReAct Agent) |
| 前端 | React 18, Ant Design, Zustand, Vite |
| 构建 | Maven |

## 项目结构

```
copaw4j/
├── pom.xml                      # 父 POM
├── copaw4j-core/                # 核心业务逻辑 (Spring Boot library)
│   └── src/main/java/io/copaw4j/core/
│       ├── agent/               # AgentFactory, AgentRegistry
│       ├── channel/             # 渠道实现
│       ├── controller/           # REST Controllers (14 个路由)
│       ├── service/             # 业务服务
│       └── model/dto/           # 领域模型
├── copaw4j-starter/             # Spring Boot 应用入口
└── copaw4j-console/            # React 单页应用前端
```

## 快速开始

### 后端启动

```bash
cd copaw4j-starter
mvn spring-boot:run
```

后端运行在 **http://localhost:8888**

### 前端启动

```bash
cd copaw4j-console
npm install
npm run dev
```

前端运行在 **http://localhost:3001** (API 代理到 :8888)

### 生产构建

```bash
# 后端
cd copaw4j-starter
mvn package -DskipTests

# 前端
cd copaw4j-console
npm run build
```

## 配置

### 环境变量

创建 `copaw4j-console/.env`:

```env
VITE_API_BASE_URL=
TOKEN=
```

### LLM Provider 配置

在 `copaw4j-starter/src/main/resources/application.yml` 中配置:

```yaml
agentscope:
  model:
    provider: openai

  openai:
    enabled: true
    api-key: ${OPENAI_API_KEY:}
    model-name: gpt-4o-mini
    stream: true
```

## 支持的 LLM Provider

| Provider | 模型 |
|----------|------|
| OpenAI | GPT-4, GPT-4o, GPT-4o-mini |
| DashScope | 通义千问 (qwen-plus, qwen-max 等) |
| Gemini | Gemini Pro, Gemini Flash |
| Anthropic | Claude 3.5 Sonnet, Claude 3 Opus |
| Ollama | 本地模型 (llama3, qwen2 等) |
| DeepSeek | DeepSeek Chat, DeepSeek Coder |
| GLM | GLM-4, GLM-4V |

## API 接口

| 接口 | 方法 | 说明 |
|------|------|------|
| `/api/v1/agents` | GET | 获取所有 Agent |
| `/api/v1/agents` | POST | 创建 Agent |
| `/api/v1/console/chat` | POST | SSE 流式对话 |
| `/api/v1/channels` | GET | 渠道配置 |
| `/api/v1/skills` | GET | Skills 列表 |
| `/api/v1/cron/jobs` | GET | 定时任务 |

## 系统架构

```
┌─────────────────────────────────────────────┐
│           copaw4j-console (React)            │
│         Ant Design + Zustand + i18n          │
└──────────────────┬──────────────────────────┘
                   │ REST / SSE
┌──────────────────▼──────────────────────────┐
│            copaw4j-starter                    │
│         Spring Boot 3.3 启动器                │
└──────────────────┬──────────────────────────┘
                   │
┌──────────────────▼──────────────────────────┐
│             copaw4j-core                     │
├─────────────────────────────────────────────┤
│  Controllers │ Services │ Agent Engine     │
├─────────────────────────────────────────────┤
│         Channel Adapters                    │
│  Telegram │ Discord │ 钉钉 │ 飞书          │
└─────────────────────────────────────────────┘
```

## License

Apache 2.0
