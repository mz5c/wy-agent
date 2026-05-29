# wy-agent 设计文档

## 概述

wy-agent 是一个开源的 Java CLI Agent 框架，让用户在终端中通过自然语言操控开发环境。它既支持交互式 REPL 会话，也支持单命令执行，具备可插拔的工具插件体系和多模型 LLM 集成能力。

## 技术栈

| 项 | 选型 | 理由 |
|----|------|------|
| 语言 | Java 17 | 用户技术栈，生态成熟 |
| CLI 框架 | Picocli + JLine 3 | Picocli 做单命令参数解析，JLine 3 做 REPL 终端界面 |
| LLM 集成 | LangChain4j | 统一抽象层，支持 OpenAI / Anthropic / Ollama 等十余种 provider |
| 构建工具 | Maven | 多模块管理成熟，广泛使用 |
| 依赖注入 | 手动管理 | 模块数量有限，不引入框架开销 |
| 配置格式 | YAML (SnakeYAML) | 可读性好，CLI 工具主流选择 |
| 插件机制 | Java SPI (ServiceLoader) | 原生机制，零依赖，支持按需打包 |

## 架构分层

```
用户交互层 (REPL / 单命令) → 会话管理层 → Agent 核心层 → 工具插件层 (SPI)
```

### 用户交互层

两种交互模式，共享同一核心：

**REPL 模式 (JLine 3)**
- 终端界面，支持输入编辑、历史记录、Tab 补全
- 内建命令以 `/` 开头，不走 LLM，零延迟
- 支持流式输出 LLM 响应和执行结果

内建命令清单：`/model`、`/config`、`/session`、`/tools`、`/confirm`、`help`、`exit`

**单命令模式 (Picocli)**
- 支持管道输入：`cat log.txt | wy-agent "分析错误"`
- 支持参数传递：`wy-agent --model claude "查看 git 状态"`
- 非交互式执行，执行完毕即退出

### 会话管理层

职责：上下文保持、历史持久化、配置管理

- 会话上下文 (对话历史、当前目录、环境变量) 序列化到本地文件
- 自动保存 & 手动快照两种方式
- 多级配置合并：命令行参数 > 项目级 `.wy-agent.yml` > 全局 `~/.wy-agent/config.yml` > 内置默认值

### Agent 核心层

职责：LLM 调用、工具调度、安全控制

- 通过 LangChain4j `ChatLanguageModel` 接口操作 LLM，模型切换不侵入核心逻辑
- 工具 SPI 注册中心：根据 LLM 返回的 function calling 选择并执行工具
- 安全引擎：对命令/操作做风险分级，白名单自动放行，灰名单确认，黑名单拒绝

### 工具插件层

通过 Java SPI (ServiceLoader) 实现，core 模块不依赖任何具体工具：

```
AgentTool 接口:
  - name()          → 工具唯一标识
  - description()   → LLM 理解的工具用途描述
  - parameters()    → JSON Schema 参数描述
  - execute()       → 执行逻辑
```

工具注册文件：`META-INF/services/com.wy.agent.spi.AgentTool`

## 模块划分 (Maven 多模块)

| 模块 | 类型 | 优先级 | 说明 |
|------|------|--------|------|
| `wy-agent-core` | 核心 | P0 | LLM 抽象、工具 SPI 接口、安全引擎、会话管理 |
| `wy-agent-repl` | 交互 | P0 | JLine 3 终端界面，内建命令 |
| `wy-agent-cli` | 交互 | P0 | Picocli 参数解析，单命令模式入口 |
| `wy-agent-config` | 配置 | P0 | YAML 配置模型、多级加载合并 |
| `wy-agent-tool-shell` | 工具 | P0 | Shell 命令执行、安全评估、输出捕获 |
| `wy-agent-tool-file` | 工具 | P0 | 文件读/写/搜索，目录遍历 |
| `wy-agent-tool-code` | 工具 | P1 | 代码搜索、项目结构分析 |
| `wy-agent-tool-git` | 工具 | P1 | Git 操作封装 |
| `wy-agent-tool-http` | 工具 | P2 | HTTP 请求 |
| `wy-agent-tool-monitor` | 工具 | P2 | 系统监控 (进程/端口/磁盘) |
| `wy-agent-bom` | 工程 | - | Bill of Materials，统一版本管理 |
| `wy-agent-dist` | 工程 | - | 分发包 (zip/tar + 启动脚本) |

## 关键设计

### 安全引擎

命令风险三级制：

| 级别 | 行为 | 示例 |
|------|------|------|
| 白名单 | 自动执行，无提示 | `ls`, `git status`, `curl -s`, `lsof` |
| 灰名单 | 用户确认后执行 | `rm`, `kill`, `git push --force`, `docker rm` |
| 黑名单 | 直接拒绝 | `sudo rm -rf /`, `chmod 777 /etc`, `dd if=/dev/zero of=/dev/sda` |

用户可配置 `safety.mode: conservative | normal | expert`，自定义黑白名单。

### 配置模型

配置（YAML）包含以下章节：`llm`、`safety`、`session`、`tools`。

llm 节：provider、model、api_key（支持 `${ENV_VAR}` 引用）、max_tokens、temperature。
safety 节：mode、whitelist、blacklist。
session 节：auto_save、max_history、persist_path。
tools 节：disabled列表。

### 错误处理

| 场景 | 策略 |
|------|------|
| LLM 调用失败 (网络/限流) | 指数退避重试 3 次，失败提示用户降级 |
| 命令执行失败 | 捕获 stderr + exit code，LLM 分析原因 |
| 工具异常 | 统一拦截，不崩溃，输出友好信息 |
| 配置解析错误 | 定位到具体行号报错 |
| 无网络降级 | 进入本地瘦模式，仅提供内建命令 + 规则匹配 |

### 交互细节

- 高危操作明确展示将要执行的命令，用户输入 `y`/`n` 确认
- 支持 `--yes` 或 `/confirm off` 跳过确认（expert 模式）
- LLM 流式输出响应，命令 stdout 实时回显
- 长输出支持管道分页或重定向到文件

## 实施优先级

```
第一阶段 (P0) : core + config + repl + cli + tool-shell + tool-file
                → 基础框架跑通，Agent 能对话能执行命令
第二阶段 (P1) : tool-code + tool-git
                → 对开发者真正有用
第三阶段 (P2) : tool-http + tool-monitor
                → 通用能力扩展
第四阶段 (P3) : tool-db (数据库) + tool-k8s (Kubernetes)
                → 垂直场景深化
```

## 发布方式

- **v1**: JAR 包分发 (zip/tar)，需 JDK 17+，启动脚本封装 `java -jar`
- **v2+**: 可选 GraalVM native-image 编译，生成原生二进制，无需 JDK
- **分发渠道**: GitHub Releases + Homebrew tap (后续)

## 测试策略

| 层级 | 覆盖范围 | 工具 |
|------|---------|------|
| 单元测试 | 安全引擎、配置解析、SPI 注册 | JUnit 5 + Mockito |
| 集成测试 | 工具端到端执行 (Shell、文件操作) | JUnit 5 + 临时目录/进程 |
| CLI 测试 | REPL 输入输出、单命令参数 | Picocli 测试 + JLine 测试 |
| LLM 集成测试 | tool definition 格式、调用链验证 | JUnit 5 (可选，需 API Key) |
