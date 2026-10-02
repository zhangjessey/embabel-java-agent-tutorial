package com.example.embabel;

import com.embabel.agent.api.annotation.AchievesGoal;
import com.embabel.agent.api.annotation.Action;
import com.embabel.agent.api.annotation.Agent;
import com.embabel.agent.api.annotation.Condition;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// ==================== Domain Model：强类型领域对象 ====================

record RefundRequest(String orderId, double amount) {}

record EligibilityResult(String orderId, boolean eligible, String reason) {}

// 退款结局的公共接口，对应思考题里 notifyCustomer(any) 的 "any"
// 退款成功 / 拒绝两种结局都实现它，notifyCustomer 通过它统一接收
interface RefundOutcome {
    String summary();
}

record RefundConfirmation(String orderId, String transactionId) implements RefundOutcome {
    @Override
    public String summary() {
        return "退款成功，订单号: " + orderId + "，交易号: " + transactionId;
    }
}

record RejectionNotice(String orderId, String reason) implements RefundOutcome {
    @Override
    public String summary() {
        return "退款被拒绝，订单号: " + orderId + "，原因: " + reason;
    }
}

record NotificationResult(String message) {}


// ==================== Agent：智能代理主体 ====================

/**
 * 智能客服退款代理 — Embabel GOAP 分岔路由示例。
 *
 * <h2>业务流程</h2>
 * <ol>
 *   <li>判断退款资格（{@code checkEligibility}）</li>
 *   <li>符合条件 → 退款（{@code processRefund}）；否则 → 拒绝（{@code rejectRefund}）</li>
 *   <li>通知客户（{@code notifyCustomer}）</li>
 * </ol>
 *
 * <h2>GOAP 条件体系</h2>
 * <table>
 *   <tr><th>条件</th><th>cost</th><th>含义</th></tr>
 *   <tr><td>{@code eligible}</td><td>0.1</td><td>符合退款条件</td></tr>
 *   <tr><td>{@code not_eligible}</td><td>0.1</td><td>不符合退款条件</td></tr>
 *   <tr><td>{@code refund_processed}</td><td>0.2</td><td>退款已处理</td></tr>
 *   <tr><td>{@code customer_notified}</td><td>0.3</td><td>客户已通知</td></tr>
 * </table>
 *
 * <h2>关键设计原则</h2>
 * <p>{@code processRefund} 与 {@code rejectRefund} 的输入类型完全相同（都是
 * {@code EligibilityResult}），类型系统无法判断此刻该退款还是拒绝。真正决定分岔的，
 * 是 {@code eligible} / {@code not_eligible} 两个运行时条件。</p>
 *
 * <p>{@code checkEligibility} 用 {@code post = {"eligible", "not_eligible"}} 让规划器在
 * 规划阶段"预知"两条分支都可达；真正走哪条，由两个 {@code @Condition} 在运行时
 * 根据 {@code eligible} 字段动态评估决定。金额是否低于 100 是 {@code checkEligibility}
 * 判断退款资格的依据。</p>
 *
 * <p>{@code notifyCustomer} 的输入对应思考题里的 {@code any}：退款成功与退款拒绝
 * 两种结局都能进入，类型系统无法靠输入类型区分走哪条分支。Java 中用公共接口
 * {@code RefundOutcome} 表达这一"任意退款结局"的语义。</p>
 */
@Agent(description = "智能客服退款代理")
public class RefundAgent {

    private static final Logger log = LoggerFactory.getLogger(RefundAgent.class);

    // ==================== Condition：世界状态条件 ====================

    @Condition(name = "eligible", cost = 0.1)
    public boolean eligible(EligibilityResult result) {
        return result != null && result.eligible();
    }

    @Condition(name = "not_eligible", cost = 0.1)
    public boolean notEligible(EligibilityResult result) {
        return result != null && !result.eligible();
    }

    @Condition(name = "refund_processed", cost = 0.2)
    public boolean refundProcessed(RefundConfirmation confirmation) {
        return confirmation != null;
    }

    @Condition(name = "customer_notified", cost = 0.3)
    public boolean customerNotified(NotificationResult result) {
        return result != null;
    }

    // ==================== Action：可执行动作单元 ====================

    @Action(post = {"eligible", "not_eligible"})
    public EligibilityResult checkEligibility(RefundRequest request) {
        // 金额是否低于 100，是判断退款资格的依据
        boolean eligible = request.amount() < 100;
        String reason = eligible
                ? "金额低于 100，符合快速退款条件"
                : "金额不低于 100，需人工审核";
        log.info("退款资格判断: orderId={}, amount={}, eligible={}",
                request.orderId(), request.amount(), eligible);
        return new EligibilityResult(request.orderId(), eligible, reason);
    }

    @Action(pre = {"eligible"}, post = {"refund_processed"})
    public RefundConfirmation processRefund(EligibilityResult result) {
        String transactionId = "TXN-" + result.orderId();
        log.info("执行退款: orderId={}, transactionId={}", result.orderId(), transactionId);
        return new RefundConfirmation(result.orderId(), transactionId);
    }

    @Action(pre = {"not_eligible"})
    public RejectionNotice rejectRefund(EligibilityResult result) {
        log.info("拒绝退款: orderId={}, reason={}", result.orderId(), result.reason());
        return new RejectionNotice(result.orderId(), result.reason());
    }

    // ==================== Goal：目标达成标记 ====================

    @AchievesGoal(description = "退款流程完成并通知客户")
    @Action(post = {"customer_notified"})
    public NotificationResult notifyCustomer(RefundOutcome outcome) {
        log.info("通知客户: {}", outcome.summary());
        return new NotificationResult(outcome.summary());
    }
}
