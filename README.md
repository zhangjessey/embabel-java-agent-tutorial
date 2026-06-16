# Embabel Java Agent Tutorial — Market Research Agent

[![Build](https://github.com/zhangjessey/embabel-java-agent-tutorial/actions/workflows/maven.yml/badge.svg)](https://github.com/zhangjessey/embabel-java-agent-tutorial/actions/workflows/maven.yml)
![Java](https://img.shields.io/badge/java_21-%23ED8B00.svg?style=flat&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/spring_boot_3.5-%236DB33F.svg?style=flat&logo=spring&logoColor=white)
![License](https://img.shields.io/badge/license-Apache_2.0-blue.svg)

A multi-step AI agent that generates market research reports, built with the
[Embabel](https://github.com/embabel/embabel-agent) framework. The Supervisor
planner automatically orchestrates data gathering and report compilation.

## How It Works

```mermaid
flowchart LR
    Input[/"自然语言输入"/] --> Parse[parseInput<br/>LLM 提取主题+竞品]
    Parse --> MR[generateMarketDataRequest<br/>纯数据映射]
    Parse --> CR[generateCompetitorAnalysisRequest<br/>纯数据映射]
    Parse --> RR[generateReportRequest<br/>纯数据映射]
    MR --> Gather[gatherMarketData<br/>LLM 采集市场数据]
    CR --> Analyze[analyzeCompetitors<br/>LLM 分析竞品]
    Gather --> Compile
    Analyze --> Compile
    RR --> Compile[compileReport<br/>LLM 汇编最终报告]
    Compile --> Output[/"FinalReport"/]
```

1. **`parseInput`** — one LLM call extracts research topic and competitor names from natural language
2. **`generate*Request`** — zero LLM calls, pure data mapping from parsed input
3. **`gatherMarketData` / `analyzeCompetitors`** — two parallel LLM calls collect market data and competitor strengths
4. **`compileReport`** — assembles all collected data into a final report

## Quick Start

### Prerequisites

- Java 21+
- Maven 3.9+
- [DeepSeek API Key](https://platform.deepseek.com/)

### Run

```bash
export DEEPSEEK_API_KEY=sk-your-key-here
./mvnw spring-boot:run
```

When the interactive shell starts:

```text
shell:>x "分析中国新能源汽车市场，对比比亚迪、蔚来、小鹏"
```

### Test

```bash
./mvnw test
```

## Project Structure

```
embabel-java-agent-tutorial/
├── src/main/java/com/example/embabel/
│   ├── agent/
│   │   └── MarketResearchAgent.java     # Agent with Supervisor planner
│   └── EmbabelApplication.java          # Spring Boot entry point
├── src/main/resources/
│   └── application.yml                  # Embabel + LLM configuration
├── src/test/                            # Unit tests
├── .github/workflows/maven.yml          # CI pipeline
├── pom.xml
└── README.md
```

## Configuration

**`application.yml`** — set your default LLM and API key:

```yaml
embabel:
  models:
    default-llm: deepseek-chat
  agent:
    platform:
      models:
        deepseek:
          api-key: ${DEEPSEEK_API_KEY}
```

## Key Design Decisions

**Why separate request types?** `MarketDataRequest`, `CompetitorAnalysisRequest`, and
`ReportRequest` are distinct record types so the Supervisor planner can statically
analyze producer-consumer dependencies and orchestrate the execution plan correctly.

**Why only one LLM call for parsing?** `parseInput` produces `ParsedInput` once, and
three downstream mapping actions (`generate*Request`) consume it with zero LLM overhead.

## Contributing

Issues and pull requests are welcome!

## License

[Apache 2.0](LICENSE)
