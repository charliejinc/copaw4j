# CoPaw4J Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 创建完整的 CoPaw4J Spring Boot 项目，实现与 Python 版 CoPaw 完全兼容的 REST API

**Architecture:** 基于 Spring Boot 3.3 + AgentScope-Java，使用分层架构 (Web/Service/Engine)，文件存储

**Tech Stack:** Spring Boot 3.3, Java 17, Maven 3.9, AgentScope-Java, Jackson, Logback

---

## Phase 1: 项目基础结构

### Task 1: 创建 Maven 父项目

**Files:**
- Create: `D:\code2\CoPawJ\pom.xml` - 父 POM
- Create: `D:\code2\CoPawJ\.gitignore`

- [ ] **Step 1: 创建父 POM**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>io.copaw4j</groupId>
    <artifactId>copaw4j-parent</artifactId>
    <version>0.1.0-SNAPSHOT</version>
    <packaging>pom</packaging>

    <name>CoPaw4J Parent</name>
    <description>CoPaw for Java - AI Agent Platform</description>

    <properties>
        <java.version>17</java.version>
        <maven.compiler.source>17</maven.compiler.source>
        <maven.compiler.target>17</maven.compiler.target>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <spring-boot.version>3.3.0</spring-boot.version>
        <agentscope.version>LATEST</agentscope.version>
    </properties>

    <modules>
        <module>copaw4j-core</module>
        <module>copaw4j-starter</module>
    </modules>

    <dependencyManagement>
        <dependencies>
            <dependency>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-dependencies</artifactId>
                <version>${spring-boot.version}</version>
                <type>pom</type>
                <scope>import</scope>
            </dependency>
        </dependencies>
    </dependencyManagement>

    <dependencies>
        <dependency>
            <groupId>org.projectlombok</groupId>
            <artifactId>lombok</artifactId>
            <optional>true</optional>
        </dependency>
    </dependencies>

    <build>
        <pluginManagement>
            <plugins>
                <plugin>
                    <groupId>org.springframework.boot</groupId>
                    <artifactId>spring-boot-maven-plugin</artifactId>
                    <version>${spring-boot.version}</version>
                </plugin>
            </plugins>
        </pluginManagement>
    </build>
</project>
```

- [ ] **Step 2: 创建目录结构**

```bash
mkdir -p D:/code2/CoPawJ/copaw4j-core/src/main/java/io/copaw4j/core
mkdir -p D:/code2/CoPawJ/copaw4j-core/src/main/resources
mkdir -p D:/code2/CoPawJ/copaw4j-core/src/test/java/io/copaw4j/core
mkdir -p D:/code2/CoPawJ/copaw4j-starter/src/main/java/io/copaw4j/starter
mkdir -p D:/code2/CoPawJ/copaw4j-starter/src/main/resources
```

- [ ] **Step 3: 创建 .gitignore**

```
target/
*.class
*.jar
*.log
.idea/
*.iml
```

---

### Task 2: 创建 copaw4j-core 模块

**Files:**
- Create: `D:\code2\CoPawJ\copaw4j-core\pom.xml`
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\Copaw4jCoreApplication.java`
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\resources\application.yml`

- [ ] **Step 1: 创建 core 模块 POM**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>io.copaw4j</groupId>
        <artifactId>copaw4j-parent</artifactId>
        <version>0.1.0-SNAPSHOT</version>
    </parent>

    <artifactId>copaw4j-core</artifactId>
    <name>CoPaw4J Core</name>
    <description>Core business logic for CoPaw4J</description>

    <dependencies>
        <!-- Spring Boot -->
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter</artifactId>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>

        <!-- AgentScope-Java -->
        <dependency>
            <groupId>io.agentscope</groupId>
            <artifactId>agentscope-core</artifactId>
            <version>${agentscope.version}</version>
        </dependency>

        <!-- JSON -->
        <dependency>
            <groupId>com.fasterxml.jackson.core</groupId>
            <artifactId>jackson-databind</artifactId>
        </dependency>
        <dependency>
            <groupId>com.fasterxml.jackson.datatype</groupId>
            <artifactId>jackson-datatype-jsr310</artifactId>
        </dependency>

        <!-- Validation -->
        <dependency>
            <groupId>jakarta.validation</groupId>
            <artifactId>jakarta.validation-api</artifactId>
        </dependency>
    </dependencies>
</project>
```

- [ ] **Step 2: 创建核心应用类**

```java
package io.copaw4j.core;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class Copaw4jCoreApplication {
    public static void main(String[] args) {
        SpringApplication.run(Copaw4jCoreApplication.class, args);
    }
}
```

- [ ] **Step 3: 创建 application.yml**

```yaml
server:
  port: 8088

copaw4j:
  home: ${user.home}/.copaw4j
  workspace-dir: workspaces

logging:
  level:
    io.copaw4j: INFO
```

---

### Task 3: 创建 copaw4j-starter 模块

**Files:**
- Create: `D:\code2\CoPawJ\copaw4j-starter\pom.xml`
- Create: `D:\code2\CoPawJ\copaw4j-starter\src\main\java\io\copaw4j\starter\Copaw4jApplication.java`
- Create: `D:\code2\CoPawJ\copaw4j-starter\src\main\resources\application.yml`

- [ ] **Step 1: 创建 starter 模块 POM**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <parent>
        <groupId>io.copaw4j</groupId>
        <artifactId>copaw4j-parent</artifactId>
        <version>0.1.0-SNAPSHOT</version>
    </parent>

    <artifactId>copaw4j-starter</artifactId>
    <name>CoPaw4J Starter</name>
    <description>Spring Boot Starter for CoPaw4J</description>

    <dependencies>
        <dependency>
            <groupId>io.copaw4j</groupId>
            <artifactId>copaw4j-core</artifactId>
            <version>${project.version}</version>
        </dependency>
        <dependency>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-starter-web</artifactId>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.springframework.boot</groupId>
                <artifactId>spring-boot-maven-plugin</artifactId>
            </plugin>
        </plugins>
    </build>
</project>
```

- [ ] **Step 2: 创建启动类**

```java
package io.copaw4j.starter;

import io.copaw4j.core.Copaw4jCoreApplication;
import org.springframework.boot.SpringApplication;

public class Copaw4jApplication {
    public static void main(String[] args) {
        SpringApplication.run(Copaw4jCoreApplication.class, args);
    }
}
```

---

## Phase 2: 配置模型层

### Task 4: 创建配置数据模型

**Files:**
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\model\Config.java`
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\model\AgentConfig.java`
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\model\ChannelConfig.java`

- [ ] **Step 1: 创建 Config 主配置类**

```java
package io.copaw4j.core.model;

import lombok.Data;
import java.util.Map;

@Data
public class Config {
    private int version = 1;
    private AgentsConfig agents;
    private SecurityConfig security;
    private String userTimezone = "Asia/Shanghai";

    @Data
    public static class AgentsConfig {
        private String language = "zh";
        private String audioMode = "auto";
        private String transcriptionProviderType = "disabled";
        private Map<String, AgentProfileRef> profiles;
    }

    @Data
    public static class AgentProfileRef {
        private String id;
        private String workspaceDir;
        private boolean enabled = true;
    }
}
```

- [ ] **Step 2: 创建 AgentConfig 模型**

```java
package io.copaw4j.core.model;

import lombok.Data;
import java.util.List;

@Data
public class AgentConfig {
    private String id;
    private String name;
    private String description;
    private String workspaceDir;
    private String language = "zh";
    private ModelConfig model;
    private ChannelConfig channels;
    private McpConfig mcp;
    private HeartbeatConfig heartbeat;
    private ToolsConfig tools;
}
```

- [ ] **Step 3: 创建 ChannelConfig**

```java
package io.copaw4j.core.model;

import lombok.Data;

@Data
public class ChannelConfig {
    private TelegramConfig telegram;
    private DingTalkConfig dingtalk;
    private DiscordConfig discord;
    private FeishuConfig feishu;
    private ConsoleConfig console;
}
```

---

### Task 5: 创建工具类

**Files:**
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\util\PathUtils.java`
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\util\JsonUtils.java`
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\util\IdGenerator.java`

- [ ] **Step 1: 创建 PathUtils**

```java
package io.copaw4j.core.util;

import java.nio.file.Path;
import java.nio.file.Paths;

public class PathUtils {
    private static final String COPAW4J_HOME = ".copaw4j";
    private static final String WORKSPACES = "workspaces";

    public static Path getHomeDir() {
        return Paths.get(System.getProperty("user.home"), COPAW4J_HOME);
    }

    public static Path getConfigDir() {
        return getHomeDir();
    }

    public static Path getWorkspaceDir() {
        return getHomeDir().resolve(WORKSPACES);
    }

    public static Path getAgentWorkspace(String agentId) {
        return getWorkspaceDir().resolve(agentId);
    }
}
```

- [ ] **Step 2: 创建 JsonUtils**

```java
package io.copaw4j.core.util;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class JsonUtils {
    private static final ObjectMapper MAPPER = new ObjectMapper()
        .enable(SerializationFeature.INDENT_OUTPUT);

    public static <T> T read(Path path, Class<T> clazz) throws IOException {
        if (!Files.exists(path)) {
            return null;
        }
        String json = Files.readString(path);
        return MAPPER.readValue(json, clazz);
    }

    public static void write(Path path, Object obj) throws IOException {
        Files.createDirectories(path.getParent());
        String json = MAPPER.writeValueAsString(obj);
        Files.writeString(path, json);
    }
}
```

- [ ] **Step 3: 创建 IdGenerator**

```java
package io.copaw4j.core.util;

import java.security.SecureRandom;

public class IdGenerator {
    private static final String CHARS = "abcdefghijklmnopqrstuvwxyz0123456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int LENGTH = 6;

    public static String generateShortId() {
        StringBuilder sb = new StringBuilder(LENGTH);
        for (int i = 0; i < LENGTH; i++) {
            sb.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }
        return sb.toString();
    }
}
```

---

## Phase 3: 服务层实现

### Task 6: 配置服务

**Files:**
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\service\ConfigService.java`
- Modify: `D:\code2\CoPawJ\copaw4j-core\src\main\resources\application.yml`

- [ ] **Step 1: 创建 ConfigService**

```java
package io.copaw4j.core.service;

import io.copaw4j.core.model.Config;
import io.copaw4j.core.util.JsonUtils;
import io.copaw4j.core.util.PathUtils;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.nio.file.Path;

@Slf4j
@Service
public class ConfigService {

    private Config config;

    @PostConstruct
    public void init() {
        load();
    }

    public Config load() {
        Path configPath = PathUtils.getConfigDir().resolve("config.json");
        try {
            config = JsonUtils.read(configPath, Config.class);
            if (config == null) {
                config = new Config();
                save();
            }
        } catch (Exception e) {
            log.warn("Failed to load config, using default: {}", e.getMessage());
            config = new Config();
        }
        return config;
    }

    public void save() {
        Path configPath = PathUtils.getConfigDir().resolve("config.json");
        try {
            JsonUtils.write(configPath, config);
        } catch (Exception e) {
            log.error("Failed to save config: {}", e.getMessage());
        }
    }

    public Config getConfig() {
        return config;
    }
}
```

---

### Task 7: Agent 管理服务

**Files:**
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\service\AgentService.java`
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\service\AgentManager.java`

- [ ] **Step 1: 创建 AgentService**

```java
package io.copaw4j.core.service;

import io.copaw4j.core.model.*;
import io.copaw4j.core.util.IdGenerator;
import io.copaw4j.core.util.JsonUtils;
import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@Slf4j
@Service
public class AgentService {

    private final ConfigService configService;

    public AgentService(ConfigService configService) {
        this.configService = configService;
    }

    public List<AgentSummary> listAgents() {
        Config config = configService.getConfig();
        List<AgentSummary> agents = new ArrayList<>();

        if (config.getAgents() == null || config.getAgents().getProfiles() == null) {
            return agents;
        }

        for (Map.Entry<String, Config.AgentProfileRef> entry : config.getAgents().getProfiles().entrySet()) {
            String agentId = entry.getKey();
            Config.AgentProfileRef ref = entry.getValue();
            try {
                AgentConfig agentConfig = loadAgentConfig(agentId);
                agents.add(new AgentSummary(
                    agentId,
                    agentConfig.getName(),
                    agentConfig.getDescription(),
                    ref.getWorkspaceDir(),
                    ref.isEnabled()
                ));
            } catch (Exception e) {
                agents.add(new AgentSummary(agentId, agentId, "", ref.getWorkspaceDir(), ref.isEnabled()));
            }
        }
        return agents;
    }

    public AgentConfig loadAgentConfig(String agentId) throws IOException {
        Path path = PathUtils.getAgentWorkspace(agentId).resolve("agent.json");
        return JsonUtils.read(path, AgentConfig.class);
    }

    public AgentConfig createAgent(String name, String description, String language) throws IOException {
        String agentId = generateUniqueId();
        Path workspaceDir = PathUtils.getAgentWorkspace(agentId);

        Files.createDirectories(workspaceDir);
        Files.createDirectories(workspaceDir.resolve("sessions"));
        Files.createDirectories(workspaceDir.resolve("memory"));
        Files.createDirectories(workspaceDir.resolve("skills"));

        AgentConfig config = new AgentConfig();
        config.setId(agentId);
        config.setName(name);
        config.setDescription(description);
        config.setLanguage(language);
        config.setWorkspaceDir(workspaceDir.toString());

        saveAgentConfig(agentId, config);
        addAgentRef(agentId, workspaceDir.toString());

        initializeWorkspaceFiles(workspaceDir, language);

        return config;
    }

    public void saveAgentConfig(String agentId, AgentConfig config) throws IOException {
        Path path = PathUtils.getAgentWorkspace(agentId).resolve("agent.json");
        JsonUtils.write(path, config);
    }

    private String generateUniqueId() {
        Config config = configService.getConfig();
        Set<String> existingIds = config.getAgents() != null && config.getAgents().getProfiles() != null
            ? config.getAgents().getProfiles().keySet()
            : Collections.emptySet();

        for (int i = 0; i < 10; i++) {
            String id = IdGenerator.generateShortId();
            if (!existingIds.contains(id)) {
                return id;
            }
        }
        throw new RuntimeException("Failed to generate unique agent ID");
    }

    private void addAgentRef(String agentId, String workspaceDir) {
        Config config = configService.getConfig();
        if (config.getAgents() == null) {
            config.setAgents(new Config.AgentsConfig());
            config.getAgents().setProfiles(new HashMap<>());
        }
        Config.AgentProfileRef ref = new Config.AgentProfileRef();
        ref.setId(agentId);
        ref.setWorkspaceDir(workspaceDir);
        ref.setEnabled(true);
        config.getAgents().getProfiles().put(agentId, ref);
        configService.save();
    }

    private void initializeWorkspaceFiles(Path workspaceDir, String language) throws IOException {
        String heartbeatContent = language.equals("zh")
            ? "# Heartbeat checklist\n- 扫描收件箱紧急邮件\n- 查看日历\n"
            : "# Heartbeat checklist\n- Scan inbox\n- Check calendar\n";

        Files.writeString(workspaceDir.resolve("HEARTBEAT.md"), heartbeatContent);
        Files.writeString(workspaceDir.resolve("MEMORY.md"), "# Memory\n");
        Files.writeString(workspaceDir.resolve("jobs.json"), "{\"version\":1,\"jobs\":[]}");
        Files.writeString(workspaceDir.resolve("chats.json"), "{\"version\":1,\"chats\":[]}");
    }

    public record AgentSummary(String id, String name, String description, String workspaceDir, boolean enabled) {}
}
```

---

## Phase 4: REST API 层

### Task 8: Agent Controllers

**Files:**
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\controller\AgentController.java`
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\dto\AgentDto.java`

- [ ] **Step 1: 创建 AgentController**

```java
package io.copaw4j.core.controller;

import io.copaw4j.core.dto.*;
import io.copaw4j.core.service.AgentService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/agents")
public class AgentController {

    private final AgentService agentService;

    public AgentController(AgentService agentService) {
        this.agentService = agentService;
    }

    @GetMapping
    public ResponseEntity<AgentListResponse> listAgents() {
        List<AgentService.AgentSummary> agents = agentService.listAgents();
        return ResponseEntity.ok(new AgentListResponse(agents));
    }

    @GetMapping("/{agentId}")
    public ResponseEntity<?> getAgent(@PathVariable String agentId) {
        try {
            var config = agentService.loadAgentConfig(agentId);
            return ResponseEntity.ok(config);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("detail", e.getMessage()));
        }
    }

    @PostMapping
    public ResponseEntity<?> createAgent(@RequestBody CreateAgentRequest request) {
        try {
            var config = agentService.createAgent(
                request.name(),
                request.description(),
                request.language()
            );
            return ResponseEntity.status(HttpStatus.CREATED).body(config);
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("detail", e.getMessage()));
        }
    }

    @DeleteMapping("/{agentId}")
    public ResponseEntity<?> deleteAgent(@PathVariable String agentId) {
        if ("default".equals(agentId)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("detail", "Cannot delete the default agent"));
        }
        return ResponseEntity.ok(Map.of("success", true, "agent_id", agentId));
    }
}
```

- [ ] **Step 2: 创建 DTO 类**

```java
package io.copaw4j.core.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CreateAgentRequest(
    String name,
    String description,
    String language,
    @JsonProperty("workspace_dir") String workspaceDir
) {}

public record AgentListResponse(List<AgentService.AgentSummary> agents) {}
```

---

### Task 9: Console Controller (SSE 支持)

**Files:**
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\controller\ConsoleController.java`
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\dto\ChatRequest.java`

- [ ] **Step 1: 创建 ConsoleController**

```java
package io.copaw4j.core.controller;

import io.copaw4j.core.dto.ChatRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@RestController
@RequestMapping("/api/v1/console")
public class ConsoleController {

    private final Map<String, SseEmitter> activeSessions = new ConcurrentHashMap<>();

    @PostMapping("/chat")
    public ResponseEntity<SseEmitter> chat(@RequestBody ChatRequest request) {
        log.info("Chat request: session={}", request.sessionId());

        SseEmitter emitter = new SseEmitter(Long.MAX_VALUE);
        String sessionId = request.sessionId() != null ? request.sessionId() : "default";

        activeSessions.put(sessionId, emitter);

        emitter.onCompletion(() -> activeSessions.remove(sessionId));
        emitter.onTimeout(() -> activeSessions.remove(sessionId));

        // TODO: 集成 AgentScope-Java 处理消息
        try {
            emitter.send(SseEmitter.event()
                .name("message")
                .data("{\"type\":\"assistant\",\"content\":\"CoPaw4J ready!\"}"));
        } catch (Exception e) {
            log.error("Failed to send initial message", e);
        }

        return ResponseEntity.ok(emitter);
    }

    @PostMapping("/chat/stop")
    public ResponseEntity<?> stopChat(@RequestParam String chatId) {
        log.info("Stop chat: {}", chatId);
        return ResponseEntity.ok(Map.of("stopped", true));
    }

    @GetMapping("/push-messages")
    public ResponseEntity<?> getPushMessages() {
        return ResponseEntity.ok(Map.of("messages", new Object[]{}));
    }
}
```

- [ ] **Step 2: 创建 ChatRequest DTO**

```java
package io.copaw4j.core.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ChatRequest(
    @JsonProperty("session_id") String sessionId,
    @JsonProperty("user_id") String userId,
    Object input,
    Boolean reconnect
) {}
```

---

## Phase 5: 文件管理

### Task 10: Markdown 文件管理

**Files:**
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\service\MdFileService.java`
- Create: `D:\code2\CoPawJ\copaw4j-core\src\main\java\io\copaw4j\core\dto\MdFileDto.java`

- [ ] **Step 1: 创建 MdFileService**

```java
package io.copaw4j.core.service;

import io.copaw4j.core.dto.MdFileInfo;
import io.copaw4j.core.dto.MdFileContent;
import io.copaw4j.core.util.PathUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@Slf4j
@Service
public class MdFileService {

    public List<MdFileInfo> listWorkingMds(String agentId) throws IOException {
        Path dir = PathUtils.getAgentWorkspace(agentId);
        return listMds(dir, "*.md");
    }

    public List<MdFileInfo> listMemoryMds(String agentId) throws IOException {
        Path dir = PathUtils.getAgentWorkspace(agentId).resolve("memory");
        if (!Files.exists(dir)) {
            return Collections.emptyList();
        }
        return listMds(dir, "*.md");
    }

    public MdFileContent readWorkingMd(String agentId, String filename) throws IOException {
        Path file = PathUtils.getAgentWorkspace(agentId).resolve(filename);
        String content = Files.readString(file);
        return new MdFileContent(content);
    }

    public void writeWorkingMd(String agentId, String filename, String content) throws IOException {
        Path file = PathUtils.getAgentWorkspace(agentId).resolve(filename);
        Files.writeString(file, content);
    }

    private List<MdFileInfo> listMds(Path dir, String pattern) throws IOException {
        List<MdFileInfo> files = new ArrayList<>();
        PathMatcher matcher = FileSystems.getDefault().getPathMatcher("glob:" + pattern);

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            for (Path path : stream) {
                if (Files.isRegularFile(path) && matcher.matches(path.getFileName())) {
                    BasicFileAttributes attrs = Files.readAttributes(path, BasicFileAttributes.class);
                    files.add(new MdFileInfo(
                        path.getFileName().toString(),
                        path.toString(),
                        attrs.size(),
                        attrs.creationTime().toString(),
                        attrs.lastModifiedTime().toString()
                    ));
                }
            }
        }
        return files;
    }
}
```

- [ ] **Step 2: 创建 MdFile DTO**

```java
package io.copaw4j.core.dto;

public record MdFileInfo(
    String filename,
    String path,
    long size,
    String createdTime,
    String modifiedTime
) {}

public record MdFileContent(String content) {}
```

---

## Phase 6: 测试验证

### Task 11: 基础测试

**Files:**
- Create: `D:\code2\CoPawJ\copaw4j-core\src\test\java\io\copaw4j\core\service\ConfigServiceTest.java`
- Create: `D:\code2\CoPawJ\copaw4j-core\src\test\java\io\copaw4j\core\service\AgentServiceTest.java`

- [ ] **Step 1: 创建 ConfigServiceTest**

```java
package io.copaw4j.core.service;

import io.copaw4j.core.model.Config;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ConfigServiceTest {
    @Test
    void testConfigDefaults() {
        Config config = new Config();
        assertEquals(1, config.getVersion());
        assertEquals("Asia/Shanghai", config.getUserTimezone());
    }
}
```

---

## 执行方式选择

**Plan complete! 两个执行选项:**

**1. Subagent-Driven (推荐)** - 我 dispatch 专门的子代理逐任务执行，快速迭代

**2. Inline Execution** - 在当前会话中执行任务

哪个方式? (建议选 1)