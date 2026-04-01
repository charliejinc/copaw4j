# CoPaw4J

AI Agent Platform built on Spring Boot 3.3 and AgentScope-Java (ReAct Agent).

[English](./README.md) | [中文](./READMEzh.md)

## Features

- **Multi-Channel Messaging**: Telegram, Discord, DingTalk, Feishu, Console
- **Multi-LLM Provider**: OpenAI, DashScope, Gemini, Anthropic, Ollama, DeepSeek, GLM
- **Skill System**: Extensible skill framework for agent capabilities
- **Cron Jobs**: Scheduled task execution
- **MCP Support**: Model Context Protocol client integration
- **SSE Streaming**: Real-time streaming responses

## Tech Stack

| Layer | Technology |
|-------|------------|
| Backend | Spring Boot 3.3, Java 17+ |
| Agent Engine | AgentScope-Java (ReAct Agent) |
| Frontend | React 18, Ant Design, Zustand, Vite |
| Build | Maven |

## Project Structure

```
copaw4j/
├── pom.xml                      # Parent POM
├── copaw4j-core/                # Core business logic (Spring Boot library)
│   └── src/main/java/io/copaw4j/core/
│       ├── agent/               # AgentFactory, AgentRegistry
│       ├── channel/             # Channel implementations
│       ├── controller/           # REST Controllers (14 routes)
│       ├── service/             # Business services
│       └── model/dto/           # Domain models
├── copaw4j-starter/             # Spring Boot application entry point
└── copaw4j-console/            # React SPA frontend
```

## Quick Start

### Backend

```bash
cd copaw4j-starter
mvn spring-boot:run
```

Backend runs on **http://localhost:8888**

### Frontend

```bash
cd copaw4j-console
npm install
npm run dev
```

Frontend runs on **http://localhost:3001** (proxies API to :8888)

### Production Build

```bash
# Backend
cd copaw4j-starter
mvn package -DskipTests

# Frontend
cd copaw4j-console
npm run build
```

## Configuration

### Environment Variables

Create `copaw4j-console/.env`:

```env
VITE_API_BASE_URL=
TOKEN=
```

### LLM Providers

Configure in `copaw4j-starter/src/main/resources/application.yml`:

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

## Supported LLM Providers

| Provider | Models |
|----------|--------|
| OpenAI | GPT-4, GPT-4o, GPT-4o-mini |
| DashScope | Qwen (qwen-plus, qwen-max, etc.) |
| Gemini | Gemini Pro, Gemini Flash |
| Anthropic | Claude 3.5 Sonnet, Claude 3 Opus |
| Ollama | Local models (llama3, qwen2, etc.) |
| DeepSeek | DeepSeek Chat, DeepSeek Coder |
| GLM | GLM-4, GLM-4V |

## API Endpoints

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/api/v1/agents` | GET | List all agents |
| `/api/v1/agents` | POST | Create agent |
| `/api/v1/console/chat` | POST | SSE streaming chat |
| `/api/v1/channels` | GET | Channel configuration |
| `/api/v1/skills` | GET | Skills list |
| `/api/v1/cron/jobs` | GET | Cron jobs |

## Architecture

```
┌─────────────────────────────────────────────┐
│           copaw4j-console (React)          │
│         Ant Design + Zustand + i18n         │
└──────────────────┬──────────────────────────┘
                   │ REST / SSE
┌──────────────────▼──────────────────────────┐
│            copaw4j-starter                   │
│         Spring Boot 3.3 Entry                │
└──────────────────┬──────────────────────────┘
                   │
┌──────────────────▼──────────────────────────┐
│             copaw4j-core                    │
├─────────────────────────────────────────────┤
│  Controllers │ Services │ Agent Engine     │
├─────────────────────────────────────────────┤
│         Channel Adapters                    │
│  Telegram │ Discord │ DingTalk │ Feishu    │
└─────────────────────────────────────────────┘
```

## License

Apache 2.0
