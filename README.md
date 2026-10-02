# Embabel Java Agent 入门教程 — 智能客服退款演示

![Java](https://img.shields.io/badge/java-%23ED8B00.svg?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring](https://img.shields.io/badge/spring-%236DB33F.svg?style=for-the-badge&logo=spring&logoColor=white)
![Apache Maven](https://img.shields.io/badge/Apache%20Maven-C71A36?style=for-the-badge&logo=Apache%20Maven&logoColor=white)

基于 [Embabel Agent 框架](https://github.com/embabel/embabel-agent) 的入门演示 — 展示 GOAP 规划器如何在"退款还是拒绝"的分岔口上，依据运行时状态自动路由并通知客户。

## 演示场景

用户提交一个退款请求，Agent 自动完成：

```
退款请求 → 判断资格 → 符合条件？退款 : 拒绝 → 通知客户
```

其中"符合条件？退款 : 拒绝"这个分岔口，类型系统无法提前判定，必须由 GOAP 规划器在运行时根据世界状态动态决策。

## 代码概览

```java
@Agent(description = "智能客服退款代理")
public class RefundAgent {

    // 条件：符合退款条件
    @Condition(name = "eligible", cost = 0.1)
    public boolean eligible(EligibilityResult result) { return result != null && result.eligible(); }

    // 条件：不符合退款条件
    @Condition(name = "not_eligible", cost = 0.1)
    public boolean notEligible(EligibilityResult result) { return result != null && !result.eligible(); }

    // 条件：退款已处理
    @Condition(name = "refund_processed", cost = 0.2)
    public boolean refundProcessed(RefundConfirmation c) { return c != null; }

    // 条件：客户已通知
    @Condition(name = "customer_notified", cost = 0.3)
    public boolean customerNotified(NotificationResult r) { return r != null; }

    // 动作 1：判断退款资格（金额是否低于 100 是判断依据，post 声明两条分支都可达）
    @Action(post = {"eligible", "not_eligible"})
    public EligibilityResult checkEligibility(RefundRequest request) { ... }

    // 动作 2：退款（仅当 eligible 成立）
    @Action(pre = {"eligible"}, post = {"refund_processed"})
    public RefundConfirmation processRefund(EligibilityResult result) { ... }

    // 动作 3：拒绝（仅当 not_eligible 成立）
    @Action(pre = {"not_eligible"})
    public RejectionNotice rejectRefund(EligibilityResult result) { ... }

    // 目标：通知客户（输入对应思考题的 notifyCustomer(any)）
    @AchievesGoal(description = "退款流程完成并通知客户")
    @Action(post = {"customer_notified"})
    public NotificationResult notifyCustomer(RefundOutcome outcome) { ... }
}
```

## 快速开始

### 前置条件

- Java 21+
- Maven 3.8+

### 克隆项目

```bash
git clone <repository-url>
cd embabel-java-agent-tutorial
```

### 运行测试

```bash
./mvnw test
```

测试会启动 Spring Boot 应用，通过 `AgentInvocation` API 提交退款请求，验证两条路径（金额低于 100 → 退款成功；金额不低于 100 → 退款拒绝）都能被正确路由。

## 执行链路详解

以两条退款请求为例，看 GOAP 规划器如何根据运行时状态自动选择路径。

### 路径一：退款成功（金额 50 < 100）

| 步骤 | 动作 | 前置条件如何被满足 |
|------|------|-------------------|
| 1 | `checkEligibility` | 输入 `RefundRequest` 存在（外部输入） |
| 2 | `processRefund` | `pre=eligible`：`checkEligibility` 产出 `eligible=true`，`@Condition eligible` 动态评估为真 |
| 3 | `notifyCustomer` | 输入 `RefundOutcome` 由 `processRefund` 的 `RefundConfirmation` 满足 |

最终通知："退款成功，订单号: ORDER-001，交易号: TXN-ORDER-001"。

### 路径二：拒绝退款（金额 150 ≥ 100）

| 步骤 | 动作 | 前置条件如何被满足 |
|------|------|-------------------|
| 1 | `checkEligibility` | 输入 `RefundRequest` 存在 |
| 2 | `rejectRefund` | `pre=not_eligible`：`checkEligibility` 产出 `eligible=false`，`@Condition not_eligible` 动态评估为真 |
| 3 | `notifyCustomer` | 输入 `RefundOutcome` 由 `rejectRefund` 的 `RejectionNotice` 满足 |

最终通知："退款被拒绝，订单号: ORDER-002，原因: 金额不低于 100，需人工审核"。

### 动态重规划

`checkEligibility` 执行前，规划器无法预知结果。执行一次后，Blackboard 中出现 `EligibilityResult`，`@Condition` 重新评估出 `eligible` 或 `not_eligible` 的真实值，规划器据此自动改走对应分支——每一步执行后都重新观察世界状态并再次规划，这正是 OODA 循环的体现。相比之下，硬编码工作流必须在代码里写死 `if (eligible) ... else ...`，规则一变就得改流程代码、加嵌套分支。

## 项目结构

```
src/main/java/com/example/embabel/
  EmbabelApplication.java   # Spring Boot 启动类
  RefundAgent.java          # 智能客服退款 Agent（条件 + 分岔路由）

src/test/java/com/example/embabel/
  RefundAgentTest.java      # E2E 测试：两条路径（退款成功 / 拒绝退款）
```

## 技术栈

| 组件 | 技术 |
|------|------|
| 框架 | Spring Boot 3.5.13 |
| Agent 框架 | Embabel 0.3.5 |
| 测试 | Embabel AgentInvocation + JUnit 5 |

## 关键设计原则

> **类型依赖只能告诉你"两条路在结构上都走得通"，无法决定此刻走哪条。** 当分岔口出现，必须把决策权交给能在运行时读懂世界状态的规划器——即用 `pre`/`post` 条件 + 动态重规划。

本例中 `processRefund` 与 `rejectRefund` 的输入类型完全相同（都是 `EligibilityResult`），区分两条路的唯一依据是 `pre=eligible` 与 `pre=not_eligible`。而 `checkEligibility` 的 `post = {"eligible", "not_eligible"}` 让规划器在规划阶段"预知"两条分支都可达，真正走哪条由 `@Condition` 在运行时动态评估决定。

## 许可

本项目基于 Apache 2.0 许可开源 — 详见 [LICENSE](LICENSE) 文件。
