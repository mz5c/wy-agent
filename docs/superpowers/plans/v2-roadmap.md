# wy-agent v2 实施计划

> **状态:** 待开发（当前已完成 v1 全部阶段 P0-P3）

**目标:** wy-agent v2 在 v1 基础上提升性能、扩展分发渠道、完善测试覆盖

---

## 1. GraalVM native-image 编译

**动机:** 消除 JDK 运行时依赖，生成原生二进制，启动时间从秒级降至毫秒级。

### 方案

- 在 `wy-agent-dist` 模块中添加 `native-maven-plugin` 配置（GraalVM 22.3+）
- 需要处理反射注册（LangChain4j、Jackson、Picocli、JLine、SnakeYAML）
- 通过 `META-INF/native-image/` 下的 reachability metadata 或 `--initialize-at-build-time` 处理类初始化

### 注意事项

- LangChain4j 0.36.2 依赖的 `okhttp`、`retrofit` 在 native-image 下可能需要额外配置
- H2 数据库可能不支持 native-image（`wy-agent-tool-db` 可以不纳入原生编译）
- JLine 3 在 native-image 下可能需要 `--enable-url-protocols=http`
- SnakeYAML 需要 `--initialize-at-build-time` 配置
- JNA (JLine native) 需要额外配置

### 优先级

中。工具链成熟但配置繁琐，可作为独立版本迭代。

---

## 2. 分发渠道扩展

### GitHub Releases (v1 即可完成)

- 配置 GitHub Actions CI，提交 tag 时自动构建并上传分发包
- 构建矩阵：macOS (x86_64 + arm64)、Linux (x86_64 + arm64)、Windows (x86_64)

### Homebrew tap

- 创建 `homebrew-wy-agent` tap 仓库
- Formula 支持从 GitHub Releases 下载或从源码构建
- 支持 native-image 版本直接分发二进制

### SDKMAN

可选分发渠道，覆盖 Java 开发者群体。

### 优先级

中（GitHub Actions 可先做）。

---

## 3. 更多 LLM Provider 支持

**现状:** v1 通过 LangChain4j 已支持 OpenAI、Anthropic、Azure OpenAI、Ollama、Google Gemini、Amazon Bedrock 等十余种 provider，但用户需要手动配置正确的 `provider` 名称。

### 改进方向

- 增加快捷参数：`wy -p openai "..."` 自动映射常见 provider 名称
- 自动检测 provider：根据 `baseUrl` 自动推断 provider 类型
- provider 配置向导：`/config init` 交互式引导配置

### 优先级

低。现有功能已覆盖主流需求。

---

## 4. LLM 集成测试

**现状:** 单元测试覆盖核心逻辑，但缺少 LLM 调用链的集成测试。

### 方案

- 使用 MockWebServer (OkHttp) 模拟 LLM API，验证工具调用循环正确性
- 可选：使用实际 API Key 运行端到端测试（`mvn test -Pintegration`）
- 覆盖场景：
  - 模型返回工具调用请求 → Agent 执行工具 → 结果回送模型
  - 多轮工具调用
  - 超时降级
  - 错误恢复（重试机制）

### 优先级

中。提升核心循环可靠性。

---

## 5. 体验优化

### REPL 体验

- 语法高亮与彩色输出
- 智能 Tab 补全（内建命令 + 工具名称）
- 命令历史搜索（Ctrl+R）
- 流式输出 LLM 响应更平滑

### 配置体验

- `/config init` 交互式引导
- 首次运行无配置时提供引导提示
- 配置热加载

### 优先级

低 - 中。取决于实际使用反馈。

---

## 实施建议

| 版本 | 内容 | 估计工作量 |
|------|------|-----------|
| v2.0 | GraalVM native-image + GitHub Actions | 2-3 天 |
| v2.1 | LLM 集成测试 + MockWebServer | 1 天 |
| v2.2 | REPL 体验优化、配置引导 | 2-3 天 |
| v3.0 | Homebrew + SDKMAN 分发 | 1 天 |

建议优先做 **GitHub Actions CI**（成本低收益高），然后按需推进 native-image。
