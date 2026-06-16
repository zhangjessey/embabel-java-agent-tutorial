package com.example.embabel.agent;

import com.embabel.agent.api.annotation.AchievesGoal;
import com.embabel.agent.api.annotation.Action;
import com.embabel.agent.api.annotation.Agent;
import com.embabel.agent.api.common.Ai;
import com.embabel.agent.api.common.PlannerType;
import com.embabel.agent.domain.io.UserInput;

import java.util.List;
import java.util.Map;

/**
 * 市场研究报告生成 Agent。
 *
 * <h3>执行流程</h3>
 * <ol>
 *   <li>一次 LLM 调用从用户自然语言中提取研究主题和竞品名称，
 *       生成结构化的 {@link ParsedInput}</li>
 *   <li>基于 ParsedInput 派生出三个独立的请求对象（零 LLM 调用，纯数据映射）</li>
 *   <li>并行收集市场数据（收入、份额）和竞品分析（优势）</li>
 *   <li>汇编所有信息，生成最终研究报告</li>
 * </ol>
 *
 * <h3>设计说明</h3>
 * <p>三个 {@code generate*Request} 方法各自返回独立的 Record 类型而非合并为一个，
 * 是为了让 Supervisor 规划器的静态依赖分析能够追踪每种类型的生产者与消费者，
 * 从而正确编排执行计划，避免因循环依赖导致死锁。</p>
 *
 * <p>LLM 仅在 {@link #parseInput} 中调用一次，解析结果通过 {@link ParsedInput} 在
 * Blackboard 上复用，后续映射动作零 LLM 开销。</p>
 *
 * <h3>用法</h3>
 * <pre>{@code
 * // 输入自然语言，Supervisor 自动编排执行
 * "分析中国新能源汽车市场，对比比亚迪、蔚来、小鹏"
 * }</pre>
 */
@Agent(
    planner = PlannerType.SUPERVISOR,
    description = "Market research report generator"
)
public class MarketResearchAgent {

    // ======================== 领域 Record ========================

    /**
     * 从用户自然语言中解析出的结构化输入。
     * <p>由 {@link #parseInput} 一次性提取，后续动作复用此对象，避免重复 LLM 调用。
     */
    public record ParsedInput(String topic, List<String> companies) {}

    /** 市场数据请求 — 包含待研究的主题 */
    public record MarketDataRequest(String topic) {}

    /** 市场数据 — 各细分市场的收入及份额 */
    public record MarketData(Map<String, String> revenues, Map<String, Double> marketShare) {}

    /** 竞品分析请求 — 待分析的竞品公司列表 */
    public record CompetitorAnalysisRequest(List<String> companies) {}

    /** 竞品分析结果 — 各公司的核心优势 */
    public record CompetitorAnalysis(Map<String, List<String>> strengths) {}

    /** 报告请求 — 研究主题及竞品列表 */
    public record ReportRequest(String topic, List<String> companies) {}

    /** 最终报告 — 标题及各章节内容 */
    public record FinalReport(String title, List<String> sections) {}

    // ==================== 阶段一：解析用户输入 ====================

    /**
     * 一次 LLM 调用从用户自然语言中提取研究主题和竞品名称列表。
     * <p>产物 {@link ParsedInput} 发布到 Blackboard，供后续映射方法复用。
     */
    @Action(description = "Parse user input to extract research topic and companies")
    public ParsedInput parseInput(UserInput userInput, Ai ai) {
        return ai.withDefaultLlm().createObject(
            "Extract the research topic and list of competitor company names from: " + userInput,
            ParsedInput.class
        );
    }

    // ==================== 阶段二：派生请求对象（纯数据映射，零 LLM 调用） ====================

    /**
     * 从 {@link ParsedInput} 提取主题，生成 {@link MarketDataRequest}。
     * <p>纯数据映射，不调用 LLM。产物发布到 Blackboard，供 {@link #gatherMarketData} 消费。
     */
    @Action(description = "Derive MarketDataRequest from parsed input")
    public MarketDataRequest generateMarketDataRequest(ParsedInput parsed) {
        return new MarketDataRequest(parsed.topic());
    }

    /**
     * 从 {@link ParsedInput} 提取竞品列表，生成 {@link CompetitorAnalysisRequest}。
     * <p>纯数据映射，不调用 LLM。产物发布到 Blackboard，供 {@link #analyzeCompetitors} 消费。
     */
    @Action(description = "Derive CompetitorAnalysisRequest from parsed input")
    public CompetitorAnalysisRequest generateCompetitorAnalysisRequest(ParsedInput parsed) {
        return new CompetitorAnalysisRequest(parsed.companies());
    }

    /**
     * 从 {@link ParsedInput} 提取主题及竞品列表，生成 {@link ReportRequest}。
     * <p>纯数据映射，不调用 LLM。产物发布到 Blackboard，供 {@link #compileReport} 消费。
     */
    @Action(description = "Derive ReportRequest from parsed input")
    public ReportRequest generateReportRequest(ParsedInput parsed) {
        return new ReportRequest(parsed.topic(), parsed.companies());
    }

    // ==================== 阶段三：数据采集（可并行执行） ====================

    /**
     * 收集市场数据：包括各细分市场的收入和市场份额。
     *
     * @param marketDataRequest 由 {@link #generateMarketDataRequest} 产出
     * @return 结构化的市场数据
     */
    @Action(description = "Gather market data including revenues and market share")
    public MarketData gatherMarketData(MarketDataRequest marketDataRequest, Ai ai) {
        return ai.withDefaultLlm().createObject(
            "Generate market data for: " + marketDataRequest.topic(),
            MarketData.class
        );
    }

    /**
     * 分析竞品：评估各自的核心优势和定位。
     *
     * @param competitorAnalysisRequest 由 {@link #generateCompetitorAnalysisRequest} 产出
     * @return 各公司的优势分析
     */
    @Action(description = "Analyze competitors: strengths and positioning")
    public CompetitorAnalysis analyzeCompetitors(CompetitorAnalysisRequest competitorAnalysisRequest, Ai ai) {
        return ai.withDefaultLlm().createObject(
            "Analyze competitors: " + String.join(", ", competitorAnalysisRequest.companies()),
            CompetitorAnalysis.class
        );
    }

    // ==================== 阶段四：汇编最终报告 ====================

    /**
     * 最终目标：将市场数据和竞品分析汇编为一份完整的市场研究报告。
     * <p>此 Action 标注了 {@link AchievesGoal}，执行成功即代表 Agent 目标达成。
     *
     * @param request    由 {@link #generateReportRequest} 产出的报告请求
     * @param marketData 由 {@link #gatherMarketData} 产出的市场数据
     * @param compData   由 {@link #analyzeCompetitors} 产出的竞品分析结果
     * @return 包含标题和各章节内容的最终报告
     */
    @AchievesGoal(description = "Compile all information into a final report")
    @Action(description = "Compile the final report")
    public FinalReport compileReport(ReportRequest request, MarketData marketData,
                                      CompetitorAnalysis compData, Ai ai) {
        return ai.withDefaultLlm().createObject(
            "Create a market research report for " + request.topic()
                + ". Market revenues: " + marketData.revenues()
                + ". Market share: " + marketData.marketShare()
                + ". Competitor strengths: " + compData.strengths(),
            FinalReport.class
        );
    }
}
