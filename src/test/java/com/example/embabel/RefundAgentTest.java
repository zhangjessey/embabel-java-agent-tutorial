package com.example.embabel;

import com.embabel.agent.api.invocation.AgentInvocation;
import com.embabel.agent.core.AgentPlatform;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link RefundAgent} 的端到端测试。
 *
 * <p>使用 {@link AgentInvocation} API 调用 Agent，验证 GOAP 的分岔路由与动态重规划：
 * 根据退款金额是否低于 100，自动走退款成功路径或拒绝退款路径。
 *
 * <p>测试要点：
 * <ul>
 *   <li>金额低于 100 → {@code eligible} → {@code processRefund} → 退款成功</li>
 *   <li>金额不低于 100 → {@code not_eligible} → {@code rejectRefund} → 退款拒绝</li>
 * </ul>
 */
@SpringBootTest
class RefundAgentTest {

    @Autowired
    private AgentPlatform agentPlatform;

    @BeforeAll
    static void setUp() {
        // 禁用交互式 Shell，避免测试环境因等待控制台输入而阻塞
        System.setProperty("embabel.agent.shell.interactive.enabled", "false");
    }

    @Test
    void shouldRefundWhenAmountBelow100() {
        // 金额 50 < 100 → eligible → processRefund → notifyCustomer（退款成功）
        RefundRequest request = new RefundRequest("ORDER-001", 50.0);

        NotificationResult result = invoke(request);

        assertNotNull(result, "结果不应为 null");
        assertTrue(result.message().contains("退款成功"),
                "金额低于 100 应退款成功，实际: " + result.message());
    }

    @Test
    void shouldRejectWhenAmountAtLeast100() {
        // 金额 150 ≥ 100 → not_eligible → rejectRefund → notifyCustomer（退款拒绝）
        RefundRequest request = new RefundRequest("ORDER-002", 150.0);

        NotificationResult result = invoke(request);

        assertNotNull(result, "结果不应为 null");
        assertTrue(result.message().contains("退款被拒绝"),
                "金额不低于 100 应被拒绝，实际: " + result.message());
    }

    private NotificationResult invoke(RefundRequest request) {
        var invocation = AgentInvocation.create(agentPlatform, NotificationResult.class);
        // 通过 bindAll（Map）方式传入，确保 it:RefundRequest 作为初始输入被正确绑定
        return invocation.invoke(Map.of("it", request));
    }
}
