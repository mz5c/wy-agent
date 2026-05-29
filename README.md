# wy-agent

开源的 Java CLI Agent 框架 — 在终端中用自然语言操控开发环境。

## 特性

- **双模式交互** — 交互式 REPL（JLine 3）+ 单命令模式（Picocli）
- **多模型 LLM 集成** — 通过 LangChain4j 支持 Anthropic、OpenAI、Ollama、DeepSeek 等十余种 Provider
- **可插拔工具插件** — Java SPI 机制，工具按需加载
- **安全引擎** — 三级风险控制（白名单自动放行 / 灰名单确认 / 黑名单拒绝）
- **会话管理** — 自动持久化对话历史，支持手动快照
- **无需框架** — 零依赖注入，轻量级纯 Java 实现

## 快速开始

### 环境要求

- JDK 17+（运行 JAR 版本）
- 或 GraalVM CE 25+（运行原生二进制版本）

### 构建

**JAR 版本**（标准构建，适用于所有 JDK 17+ 环境）：

```bash
mvn clean package -DskipTests
```

构建产物在 `wy-agent-dist/target/`，解压即可使用：

```bash
tar xzf wy-agent-dist/target/wy-agent-*-dist.tar.gz
cd wy-agent-*/
```

**原生二进制版本**（GraalVM native-image，毫秒级启动，无需 JDK 运行时）：

```bash
# 使用 GraalVM 构建（需设置 JAVA_HOME 或 GRAALVM_HOME 指向 GraalVM）
JAVA_HOME=/path/to/graalvm mvn clean package -DskipTests -Dnative -pl wy-agent-native -am
```

构建产物在 `wy-agent-native/target/`：
- `wy` — CLI 模式原生二进制（75MB）
- `wy-repl` — REPL 模式原生二进制（77MB）

可以直接运行：

```bash
./wy-agent-native/target/wy --help
./wy-agent-native/target/wy-repl
```

使用方式与 JAR 版本相同，启动时间从秒级降至毫秒级。也可以将二进制复制到分发包 `native/` 目录，启动脚本会自动检测并优先使用。

### 配置

复制示例配置文件并填入 API Key：

```bash
cp .wy-agent.example.yml ~/.wy-agent/config.yml
# 编辑 ~/.wy-agent/config.yml，设置 llm.apiKey
```

支持环境变量引用：`apiKey: ${ANTHROPIC_API_KEY}`，也支持直接填入密钥字符串。

### 使用

**REPL 模式** — 交互式会话：

```bash
./bin/wy
```

```
wy-agent v0.1.0-SNAPSHOT
Type '/help' for commands, 'exit' to quit.
━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━

You > 查看当前目录有哪些 Java 文件
```

**单命令模式** — 一次执行：

```bash
./bin/wy "查看 git 状态"
./bin/wy -m claude-sonnet-4-20250514 "分析这段代码"
```

**管道输入**：

```bash
cat log.txt | ./bin/wy "分析这些错误日志"
git diff | ./bin/wy "帮我把这些改动生成 commit message"
```

## 内建命令

| 命令 | 说明 |
|------|------|
| `/model <name>` | 切换 LLM 模型 |
| `/config [key=value]` | 查看或修改配置 |
| `/session [new\|list\|save\|load]` | 会话管理 |
| `/tools` | 列出所有可用工具 |
| `/confirm on\|off` | 开启/关闭操作确认 |
| `/help` | 帮助信息 |
| `exit` | 退出 |

## 工具列表

所有工具有 ServiceLoader 自动加载，配置 `tools.disabled` 可禁用：

| 工具 | 名称 | 用途 |
|------|------|------|
| Shell 命令 | `shell_exec` | 执行 shell 命令并捕获输出 |
| 文件读取 | `file_read` | 读取文件内容 |
| 文件写入 | `file_write` | 写入或追加文件 |
| 文件搜索 | `file_search` | 按 glob 模式搜索文件 |
| 目录树 | `project_tree` | 显示项目目录树 |
| 代码搜索 | `code_search` | 正则/文本搜索代码 |
| Git 状态 | `git_status` | 查看工作区状态 |
| Git 日志 | `git_log` | 查看提交历史 |
| Git 对比 | `git_diff` | 查看工作区/提交差异 |
| HTTP 请求 | `http_request` | 发送 HTTP 请求（GET/POST/PUT/DELETE 等）|
| 系统信息 | `sys_info` | 查看 OS/CPU/内存/磁盘 |
| 进程列表 | `process_list` | 查看系统进程 |
| 端口检查 | `port_check` | 检查端口连通性 |
| 数据库查询 | `db_query` | 执行 SELECT 查询 |
| 数据库执行 | `db_execute` | 执行 DML/DDL |
| 数据库表列表 | `db_tables` | 查看数据库表 |
| 数据库模式 | `db_schema` | 查看表结构 |
| Kubernetes Pods | `k8s_pods` | 查看 Pod 列表 |
| Kubernetes 日志 | `k8s_logs` | 查看 Pod 日志 |
| Kubernetes 部署 | `k8s_deployments` | 查看 Deployment 列表 |
| Kubernetes 服务 | `k8s_services` | 查看 Service 列表 |

## 配置参考

完整配置项，默认值可直接运行无需配置（需设置 API Key）：

```yaml
llm:
  provider: anthropic      # LLM 提供商
  model: claude-sonnet-4    # 模型名称
  apiKey: ${ANTHROPIC_API_KEY}  # API Key（支持环境变量引用）
  baseUrl:                 # 自定义 API 地址（可选）
  maxTokens: 4096
  temperature: 0.3

safety:
  mode: normal             # conservative | normal | expert
  whitelist: []            # 自动执行命令列表
  blacklist: []            # 拒绝执行命令列表

session:
  autoSave: true
  maxHistory: 100
  persistPath: ~/.wy-agent/sessions/

tools:
  disabled: []             # 禁用的工具名称列表
```

配置查找顺序（后覆盖前）：
1. 内置默认值
2. `~/.wy-agent/config.yml`（全局）
3. `.wy-agent.yml`（项目级，当前目录）
4. 命令行参数

## 运行日志

日志文件位于 `~/.wy-agent/logs/wy-agent.log`，按天滚动，保留 7 天：

```bash
tail -f ~/.wy-agent/logs/wy-agent.log
```

## 模块架构

```
用户交互层
├── REPL 模式 (JLine 3)    — wy-agent-repl
└── 单命令模式 (Picocli)   — wy-agent-cli
        ↓
会话管理层                  — wy-agent-core
├── 对话上下文持久化
├── 多级配置合并
└── 历史管理
        ↓
Agent 核心层               — wy-agent-core
├── LLM 调用 (LangChain4j)
├── 工具调度 (SPI)
└── 安全引擎
        ↓
工具插件层 (SPI)            — wy-agent-tool-*
├── tool-shell  ├── tool-code   ├── tool-http    ├── tool-db
├── tool-file    ├── tool-git    ├── tool-monitor └── tool-k8s
```

## 开发

### 项目结构

```
wy-agent/
├── wy-agent-bom/           # BOM 统一版本管理
├── wy-agent-config/        # 配置加载与模型
├── wy-agent-core/          # 核心：LLM 抽象、SPI 接口、安全引擎、会话
├── wy-agent-repl/          # REPL 终端 (JLine 3)
├── wy-agent-cli/           # 单命令 CLI (Picocli)
├── wy-agent-tool-shell/    # Shell 命令执行
├── wy-agent-tool-file/     # 文件操作
├── wy-agent-tool-code/     # 代码搜索
├── wy-agent-tool-git/      # Git 操作
├── wy-agent-tool-http/     # HTTP 请求
├── wy-agent-tool-monitor/  # 系统监控
├── wy-agent-tool-db/       # 数据库
├── wy-agent-tool-k8s/      # Kubernetes
├── wy-agent-native/        # GraalVM native-image 构建
└── wy-agent-dist/          # 分发包
```

### 构建命令

```bash
mvn clean test                        # 运行全部测试
mvn clean package -DskipTests         # 打包分发包
mvn test -pl wy-agent-core            # 运行单个模块测试
# 原生二进制（需 GraalVM + -Dnative 激活 profile）
JAVA_HOME=/path/to/graalvm \
  mvn clean package -DskipTests -Dnative -pl wy-agent-native -am
```

### 添加新工具

1. 创建新模块 `wy-agent-tool-xxx`，在 pom.xml 中依赖 `wy-agent-core`
2. 实现 `AgentTool` 接口：`name()`、`description()`、`parameters()`、`execute()`
3. 在 `META-INF/services/com.wy.agent.core.spi.AgentTool` 注册实现类
4. 在 `wy-agent-dist/pom.xml` 中添加模块依赖

## License

MIT
