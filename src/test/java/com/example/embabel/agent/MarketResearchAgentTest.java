package com.example.embabel.agent;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for {@link MarketResearchAgent} domain records and pure-data-mapping actions.
 *
 * <p>Actions that call LLMs ({@code parseInput}, {@code gatherMarketData},
 * {@code analyzeCompetitors}, {@code compileReport}) are covered by integration tests
 * using {@code FakeOperationContext}. These unit tests focus on the record types
 * and the zero-LLM data-mapping actions that can be tested in isolation.
 */
class MarketResearchAgentTest {

    private final MarketResearchAgent agent = new MarketResearchAgent();

    // ---- Record tests ----

    @Test
    void testParsedInput() {
        var input = new MarketResearchAgent.ParsedInput("电动汽车", List.of("比亚迪", "特斯拉"));
        assertEquals("电动汽车", input.topic());
        assertEquals(List.of("比亚迪", "特斯拉"), input.companies());
    }

    @Test
    void testMarketDataRequest() {
        var request = new MarketResearchAgent.MarketDataRequest("新能源汽车");
        assertEquals("新能源汽车", request.topic());
    }

    @Test
    void testMarketData() {
        var data = new MarketResearchAgent.MarketData(
                Map.of("纯电", "500亿", "混动", "300亿"),
                Map.of("比亚迪", 0.35, "特斯拉", 0.25)
        );
        assertEquals(2, data.revenues().size());
        assertEquals("500亿", data.revenues().get("纯电"));
        assertEquals(0.35, data.marketShare().get("比亚迪"));
    }

    @Test
    void testCompetitorAnalysisRequest() {
        var request = new MarketResearchAgent.CompetitorAnalysisRequest(
                List.of("比亚迪", "蔚来", "小鹏")
        );
        assertEquals(3, request.companies().size());
        assertTrue(request.companies().contains("蔚来"));
    }

    @Test
    void testCompetitorAnalysis() {
        var analysis = new MarketResearchAgent.CompetitorAnalysis(
                Map.of("比亚迪", List.of("电池技术", "垂直整合"),
                       "蔚来", List.of("换电模式", "用户服务"))
        );
        assertEquals(2, analysis.strengths().size());
        assertEquals(List.of("电池技术", "垂直整合"), analysis.strengths().get("比亚迪"));
    }

    @Test
    void testReportRequest() {
        var request = new MarketResearchAgent.ReportRequest(
                "新能源汽车",
                List.of("比亚迪", "蔚来")
        );
        assertEquals("新能源汽车", request.topic());
        assertEquals(2, request.companies().size());
    }

    @Test
    void testFinalReport() {
        var report = new MarketResearchAgent.FinalReport(
                "新能源汽车市场研究报告",
                List.of("市场概况", "竞品分析", "趋势展望")
        );
        assertEquals("新能源汽车市场研究报告", report.title());
        assertEquals(3, report.sections().size());
    }

    // ---- Pure data-mapping action tests (zero LLM) ----

    @Test
    void testGenerateMarketDataRequest() {
        var parsed = new MarketResearchAgent.ParsedInput("AI 芯片", List.of("NVIDIA", "AMD"));
        var result = agent.generateMarketDataRequest(parsed);
        assertEquals("AI 芯片", result.topic());
    }

    @Test
    void testGenerateCompetitorAnalysisRequest() {
        var parsed = new MarketResearchAgent.ParsedInput("云计算", List.of("AWS", "Azure", "GCP"));
        var result = agent.generateCompetitorAnalysisRequest(parsed);
        assertEquals(List.of("AWS", "Azure", "GCP"), result.companies());
    }

    @Test
    void testGenerateReportRequest() {
        var parsed = new MarketResearchAgent.ParsedInput("5G 通信", List.of("华为", "爱立信"));
        var result = agent.generateReportRequest(parsed);
        assertEquals("5G 通信", result.topic());
        assertEquals(List.of("华为", "爱立信"), result.companies());
    }

    // ---- Edge cases ----

    @Test
    void testParsedInputEmptyCompanies() {
        var input = new MarketResearchAgent.ParsedInput("太阳能", List.of());
        assertEquals("太阳能", input.topic());
        assertTrue(input.companies().isEmpty());
    }

    @Test
    void testMarketDataEmpty() {
        var data = new MarketResearchAgent.MarketData(Map.of(), Map.of());
        assertTrue(data.revenues().isEmpty());
        assertTrue(data.marketShare().isEmpty());
    }
}
