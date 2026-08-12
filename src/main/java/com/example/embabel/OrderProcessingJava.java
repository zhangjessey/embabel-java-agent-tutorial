package com.example.embabel;

import com.embabel.agent.api.annotation.AchievesGoal;
import com.embabel.agent.api.annotation.Action;
import com.embabel.agent.api.annotation.Agent;
import com.embabel.agent.api.annotation.Condition;
import com.embabel.agent.api.common.OperationContext;
import com.embabel.agent.domain.io.UserInput;

// ==================== Domain Model：强类型领域对象 ====================
record Order(String orderId, String userId) {}
record User(String userId, boolean verified) {}
record ProcessedOrder(String orderId) {}

// ==================== Agent：智能代理主体 ====================

/**
 * 订单处理代理 — Embabel GOAP 规划器入门示例。
 *
 * <h2>业务流程</h2>
 * <ol>
 *   <li>用户提交输入 → 创建订单（{@code createOrder}）</li>
 *   <li>校验用户身份 → 标记已验证（{@code verifyUser}）</li>
 *   <li>订单 + 用户就绪 → 完成处理（{@code finishOrder}）</li>
 * </ol>
 *
 * <h2>GOAP 条件体系</h2>
 * <table>
 *   <tr><th>条件</th><th>cost</th><th>含义</th></tr>
 *   <tr><td>{@code hasUserInput}</td><td>0.0</td><td>用户输入已就绪</td></tr>
 *   <tr><td>{@code orderCreated}</td><td>0.1</td><td>订单已创建</td></tr>
 *   <tr><td>{@code userVerified}</td><td>0.2</td><td>用户已验证</td></tr>
 *   <tr><td>{@code orderReady}</td><td>0.3</td><td>订单和用户均已就绪</td></tr>
 * </table>
 *
 * <h2>关键设计原则</h2>
 * <p>每个 {@code @Action(post = ...)} 声明的 postcondition 必须在当前动作执行后
 * <strong>真实成立</strong>，不能依赖后续动作来补足。否则 GOAP 规划器会检测到
 * WorldState 不一致而陷入 stuck 状态。</p>
 *
 * <p>本例中 {@code orderReady} 的正确归属是 {@code verifyUser}（执行后 Order 和 User
 * 都存在），而非 {@code createOrder}（执行后仅有 Order，缺少 User）。</p>
 */
@Agent(description = "订单处理代理")
public class OrderProcessingJava {

    // ==================== Condition：前置/后置条件检查 ====================

    @Condition(cost = 0.0)
    public boolean hasUserInput(UserInput userInput) {
        return userInput != null;
    }

    @Condition(cost = 0.1)
    public boolean orderCreated(Order order) {
        return order != null;
    }

    @Condition(cost = 0.2)
    public boolean userVerified(User user) {
        return user != null && user.verified();
    }

    @Condition(cost = 0.3)
    public boolean orderReady(Order order, User user) {
        return order != null && userVerified(user);
    }

    // ==================== Action：可执行动作单元 ====================

    @Action(post = {"orderCreated"})
    public Order createOrder(UserInput userInput, OperationContext context) {
        return new Order("ORDER-123", userInput.getContent().split(" ")[0]);
    }

    @Action(post = {"orderReady"})
    public User verifyUser(Order order) {
        return new User(order.userId(), true);
    }

    // ==================== Goal：目标达成标记 ====================

    @AchievesGoal(description = "订单已处理完成")
    @Action(pre = {"orderReady"})
    public ProcessedOrder finishOrder(Order order, User user) {
        return new ProcessedOrder(order.orderId());
    }
}
