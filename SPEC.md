# CoPaw4J - 设计文档

## 项目概述

- **项目名**: CoPaw4J (CoPaw for Java)
- **项目类型**: 独立 Java 后端应用
- **核心功能**: AI Agent 管理和运行平台，支持多渠道集成、Skill 系统、定时任务
- **技术栈**: Spring Boot 3.x + AgentScope-Java + Java 17+
- **目标**: 完整迁移 Python 版 CoPaw，保持前端 API 兼容

---

## 一、架构设计

### 1.1 系统架构图

```
┌─────────────────────────────────────────────────────────────┐
│                        CoPaw4J                               │
├─────────────────────────────────────────────────────────────┤
│  Web Layer (Spring Boot WebFlux / WebMvc)                    │
│  ├─ REST API Controllers                                     │
│  ├─ WebSocket (实时对话流)                                   │
│  └─ SSE (Server-Sent Events)                                 │
├─────────────────────────────────────────────────────────────┤
│  Service Layer                                               │
│  ├─ AgentManagementService (Agent 生命周期管理)             │
│  ├─ ChannelService (多渠道消息收发)                         │
│  ├─ SkillService (Skill 加载/执行)                          │
│  ├─ CronService (定时任务调度)                              │
│  ├─ ConfigService (配置管理)                                │
│  └─ McpService (MCP 客户端管理)                            │
├─────────────────────────────────────────────────────────────┤
│  Agent Engine (AgentScope-Java)                             │
│  ├─ ReAct Agent                                             │
│  ├─ Memory (Markdown + Vector)                             │
│  ├─ Tools (内置 + 自定义)                                   │
│  └─ Streaming Response                                      │
├─────────────────────────────────────────────────────────────┤
│  Channel Adapters (Java SDKs)                               │
│  ├─ Telegram Bot API                                        │
│  ├─ Discord Bot API                                         │
│  ├─ 钉钉 (DingTalk)                                          │
│  ├─ 飞书 (Feishu)                                            │
│  ├─ 企业微信 (WeCom)                                         │
│  ├─ QQ (mirai/OneBot)                                       │
│  ├─ iMessage (AppleScript)                                  │
│  └─ Console (Web UI)                                         │
├─────────────────────────────────────────────────────────────┤
│  Storage Layer (文件系统)                                   │
│  ├─ JSON 配置 (config.json, agent.json)                    │
│  ├─ Markdown 文件 (PROFILE.md, MEMORY.md, HEARTBEAT.md)    │
│  └─ 工作空间 (workspaces/{agent_id}/)                       │
└─────────────────────────────────────────────────────────────┘
```

### 1.2 技术选型

| 层级 | 技术 | 版本 |
|------|------|------|
| 框架 | Spring Boot | 3.3.x |
| 语言 | Java | 17+ |
| 构建 | Maven | 3.9+ |
| Agent 引擎 | AgentScope-Java | 最新版 |
| Web | Spring WebFlux | 3.3.x |
| 异步 | Project Reactor | 3.6.x |
| 配置 | SnakeYAML | 2.x |
| JSON | Jackson | 2.16.x |
| 日志 | SLF4J + Logback | - |

---

## 二、模块设计

### 2.1 Maven 模块结构

```
copaw4j/
├── copaw4j-parent/           # 父 POM
├── copaw4j-api/               # REST API 定义 (OpenAPI)
├── copaw4j-core/              # 核心业务逻辑
│   ├── src/main/java/io/copaw4j/core/
│   │   ├── config/            # 配置加载
│   │   ├── service/           # 服务层
│   │   ├── agent/             # Agent 相关
│   │   ├── channel/          # 渠道适配
│   │   ├── skill/             # Skill 系统
│   │   ├── cron/              # 定时任务
│   │   └── mcp/               # MCP 协议
├── copaw4j-channel-telegram/  # Telegram 渠道
├── copaw4j-channel-discord/   # Discord 渠道
├── copaw4j-channel-dingtalk/  # 钉钉渠道
├── copaw4j-channel-feishu/    # 飞书渠道
├── copaw4j-channel-wecom/     # 企业微信渠道
├── copaw4j-console/           # 前端 UI (React + Ant Design)
└── copaw4j-starter/           # Spring Boot Starter
```

### 2.2 核心模块说明

#### copaw4j-api
- 定义所有 REST API 接口 (与 Python 版完全兼容)
- 使用 SpringDoc OpenAPI 生成 Swagger 文档
- 定义 Request/Response DTO

#### copaw4j-core
- Agent 生命周期管理
- 配置加载与持久化 (JSON 文件)
- Markdown 文件管理 (AgentMdManager)
- Skill 扫描与加载
- Cron 任务调度

#### copaw4j-channel-*
- 各渠道的消息适配器
- 实现统一的 Channel 接口
- 处理消息格式转换

---

## 三、API 接口设计

### 3.1 接口列表 (与 Python 版完全兼容)

| 路由 | 方法 | 说明 |
|------|------|------|
| `/agents` | GET | 获取所有 Agent 列表 |
| `/agents` | POST | 创建新 Agent |
| `/agents/{agentId}` | GET | 获取 Agent 详情 |
| `/agents/{agentId}` | PUT | 更新 Agent 配置 |
| `/agents/{agentId}` | DELETE | 删除 Agent |
| `/agents/{agentId}/toggle` | PATCH | 启用/禁用 Agent |
| `/agents/{agentId}/files` | GET | 获取工作空间文件列表 |
| `/agents/{agentId}/files/{filename}` | GET/PUT | 读写文件 |
| `/agents/{agentId}/memory` | GET | 获取内存文件列表 |
| `/config/channels` | GET/PUT | 获取/更新渠道配置 |
| `/config/heartbeat` | GET/PUT | 获取/更新心跳配置 |
| `/skills` | GET | 获取工作空间 Skills |
| `/skills/pool` | GET | 获取技能池 |
| `/skills/{skill_name}/enable` | POST | 启用 Skill |
| `/skills/{skill_name}/disable` | POST | 禁用 Skill |
| `/cron/jobs` | GET | 获取定时任务列表 |
| `/cron/jobs` | POST | 创建定时任务 |
| `/cron/jobs/{job_id}/run` | POST | 手动执行任务 |
| `/console/chat` | POST | 流式对话 (SSE) |
| `/console/chat/stop` | POST | 停止对话 |
| `/mcp/clients` | GET/PUT/DELETE | MCP 客户端管理 |
| `/messages` | GET | 消息历史 |
| `/files` | GET/POST | 文件上传/下载 |
| `/settings` | GET/PUT | 全局设置 |

### 3.2 接口兼容说明

- **前缀**: Python 版使用 `/api/v1` 前缀，Java 版保持一致
- **认证**: Header `X-Agent-Id` 或 `Authorization: Bearer`
- **响应格式**: JSON (与 Python 版一致)
- **错误码**: HTTP 标准状态码 + 业务错误码

---

## 四、数据模型

### 4.1 配置文件结构 (config.json)

```json
{
  "version": 1,
  "agents": {
    "language": "zh",
    "audio_mode": "auto",
    "transcription_provider_type": "disabled",
    "llm_routing": {...}
  },
  "security": {
    "tool_guard": {...},
    "file_guard": {...},
    "skill_scanner": {...}
  },
  "user_timezone": "Asia/Shanghai"
}
```

### 4.2 Agent 配置 (agent.json)

```json
{
  "id": "abc123",
  "name": "My Agent",
  "description": "Agent 描述",
  "workspace_dir": "/path/to/workspace",
  "language": "zh",
  "model": {...},
  "channels": {...},
  "mcp": {...},
  "heartbeat": {...},
  "tools": {...}
}
```

---

## 五、工作流程

### 5.1 Agent 启动流程

```
1. 加载 config.json
2. 初始化 Agent 配置
3. 加载 Skills (扫描 /skills 目录)
4. 初始化 Channels (配置中的渠道)
5. 启动 MCP 客户端 (如果有)
6. 注册 Cron 任务 (如果有)
7. 启动 AgentScope Agent 实例
8. 就绪
```

### 5.2 消息处理流程

```
1. Channel 接收消息
2. 转换为统一消息格式
3. 获取当前 Agent 实例
4. AgentScope-Java 处理
5. 流式响应返回
6. Channel 发送响应
```

---

## 六、关键实现细节

### 6.1 配置加载

```java
@Service
public class ConfigService {
    private static final Path CONFIG_DIR =
        Paths.get(System.getProperty("user.home"), ".copaw4j");
    private static final Path CONFIG_FILE = CONFIG_DIR.resolve("config.json");

    public Config load() {...}
    public void save(Config config) {...}
}
```

### 6.2 Markdown 文件管理

```java
public class AgentMdManager {
    public List<MdFileInfo> listWorkingMds() {...}
    public String readWorkingMd(String filename) {...}
    public void writeWorkingMd(String filename, String content) {...}
    public List<MdFileInfo> listMemoryMds() {...}
}
```

### 6.3 Skill 加载

```java
@Service
public class SkillService {
    public List<SkillSpec> listSkills(Path workspaceDir) {...}
    public void enableSkill(String skillName) {...}
    public void disableSkill(String skillName) {...}
}
```

### 6.4 流式响应 (SSE)

```java
@GetMapping(value = "/console/chat", produces = MediaType.TEXT_EVENT_STREAM)
public Flux<String> chat(@RequestBody AgentRequest request) {
    return agent.reply(request).map(this::toSseFormat);
}
```

---

## 七、部署方式

### 7.1 开发模式

```bash
./mvnw spring-boot:run
```

### 7.2 生产打包

```bash
./mvnw package -DskipTests
java -jar copaw4j-starter/target/copaw4j-starter-*.jar
```

### 7.3 Docker 部署

```dockerfile
FROM eclipse-temurin:17-jre-alpine
COPY target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
```

---

## 八、后续工作

1. **项目初始化**: 创建 Maven 项目结构
2. **API 层实现**: 实现 REST Controllers (完全兼容 Python 版)
3. **核心服务实现**: Agent/Config/Skill/Cron 服务
4. **渠道适配器**: 各渠道 SDK 集成
5. **AgentScope 集成**: Agent 引擎对接
6. **测试**: 单元测试 + 集成测试
7. **文档**: API 文档

---

## 实现状态

### 已完成

- [x] Maven 项目结构 (父 POM + copaw4j-core + copaw4j-starter + copaw4j-console)
- [x] 配置模型 (Config, AgentConfig, ChannelConfig 等)
- [x] 工具类 (PathUtils, JsonUtils, IdGenerator)
- [x] 服务层 (ConfigService, AgentService, MdFileService)
- [x] REST API Controllers (全部 14 个路由)
- [x] AgentScope-Java 集成 (AgentFactory, AgentRegistry)
- [x] 渠道框架 (Channel 接口 + ChannelManager)
- [x] 渠道实现 (Telegram, Discord, DingTalk, Feishu, Console)
- [x] LLM 集成 (ModelProviderService 支持多 Provider)
- [x] 前端迁移 (copaw4j-console React 项目)
- [x] 单元测试

### TODO

- [ ] 完善 AgentScope-Java 实际 LLM 集成
- [ ] 实现 Telegram Bot 完整功能
- [ ] 实现 Discord Bot 完整功能
- [ ] 实现钉钉/飞书 Webhook 处理器
- [ ] 实现 Skill 扫描和加载系统
- [ ] 实现 Cron 任务调度
- [ ] 实现 MCP 客户端
- [ ] 完善认证系统
- [ ] 集成测试
- [ ] API 文档
- [ ] 前后端联调测试

---

## 九、注意事项

1. 保持 API 接口与 Python 版完全一致，前端无需修改
2. 文件存储路径保持兼容 (`~/.copaw4j/`)
3. 使用 AgentScope-Java 作为核心引擎
4. 支持热重载配置 (无需重启服务)
5. 保留 Python 版的命令行工具理念 (可选)
