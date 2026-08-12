package com.example.embabel.agent;

import com.embabel.agent.api.invocation.AgentInvocation;
import com.embabel.agent.core.AgentPlatform;
import com.embabel.agent.domain.io.UserInput;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

/**
 * {@link com.example.embabel.OrderProcessingJava} Agent 的端到端测试。
 *
 * <p>使用 {@link AgentInvocation} API 调用 Agent，验证从用户输入到订单处理完成
 * 的完整 GOAP 规划与执行流程。
 *
 * <p>测试要点：
 * <ul>
 *   <li>Agent 能被 Embabel 框架正确发现并部署</li>
 *   <li>GOAP 规划器能生成正确的动作序列</li>
 *   <li>所有 Action 执行完毕后产出预期的 {@code ProcessedOrder}</li>
 * </ul>
 */
@SpringBootTest
class OrderProcessingJavaTest {

    @Autowired
    private AgentPlatform agentPlatform;

    @BeforeAll
    static void setUp() {
        // 禁用交互式 Shell，避免测试环境因等待控制台输入而阻塞
        System.setProperty("embabel.agent.shell.interactive.enabled", "false");
    }

    @Test
    void shouldProcessOrderEndToEnd() {
        UserInput userInput = new UserInput("alice 下单了");

        // 用 Object.class 作为返回类型：ProcessedOrder 是包私有的 record，
        // 测试类在子包中无法直接访问，通过 toString() 验证结果内容
        var invocation = AgentInvocation.create(agentPlatform, Object.class);

        Object result = invocation.invoke(userInput);

        assertNotNull(result, "结果不应为 null");
        assertTrue(result.toString().contains("ORDER-123"),
                "结果应包含 ORDER-123，实际: " + result);
    }
}
