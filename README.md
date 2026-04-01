# CoPaw4J

CoPaw for Java - AI Agent Platform with AgentScope-Java

## 项目结构

```
copaw4j/
├── copaw4j-parent/           # 父 POM
├── copaw4j-core/             # 核心业务逻辑
├── copaw4j-starter/          # Spring Boot 启动器
├── copaw4j-console/         # 前端 UI (React + Ant Design)
└── SPEC.md                   # 设计文档
```

## 快速开始

### 1. 安装前端依赖

```bash
cd copaw4j-console
npm install
```

### 2. 配置环境变量

创建 `copaw4j-console/.env` 文件:

```env
VITE_API_BASE_URL=
TOKEN=
```

### 3. 启动后端 (开发模式)

```bash
cd copaw4j-starter
mvn spring-boot:run
```

后端将在 http://localhost:8080 启动。

### 4. 启动前端 (开发模式)

```bash
cd copaw4j-console
npm run dev
```

前端将在 http://localhost:5173 启动，自动代理 API 请求到后端。

### 5. 配置 LLM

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

  # 或者使用 DashScope (阿里云 Qwen)
  # dashscope:
  #   enabled: true
  #   api-key: ${DASHSCOPE_API_KEY:}
  #   model-name: qwen-plus
```

## 支持的 LLM Provider

- **OpenAI**: GPT-4, GPT-4o-mini 等
- **DashScope**: Qwen 通义千问
- **Google Gemini**: Gemini 模型
- **Anthropic**: Claude 模型
- **Ollama**: 本地模型
- **DeepSeek**: DeepSeek 模型
- **GLM**: 智谱 GLM 模型

## API 端点

| 端点 | 方法 | 说明 |
|------|------|------|
| `/api/v1/agents` | GET | 获取所有 Agent |
| `/api/v1/agents` | POST | 创建新 Agent |
| `/api/v1/console/chat` | POST | SSE 流式对话 |
| `/api/v1/console/chat/stop` | POST | 停止对话 |
| `/api/v1/channels` | GET | 获取渠道配置 |
| `/api/v1/skills` | GET | 获取 Skills |
| `/api/v1/cron/jobs` | GET | 获取定时任务 |

## 技术栈

- **后端**: Spring Boot 3.3, AgentScope-Java, Java 17+
- **前端**: React 18, Ant Design, Zustand, Vite
- **Agent 引擎**: AgentScope-Java (ReAct Agent)

## License

Apache 2.0