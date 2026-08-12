# Embabel Java Agent 入门教程 — 订单处理演示

![Java](https://img.shields.io/badge/java-%23ED8B00.svg?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring](https://img.shields.io/badge/spring-%236DB33F.svg?style=for-the-badge&logo=spring&logoColor=white)
![Apache Maven](https://img.shields.io/badge/Apache%20Maven-C71A36?style=for-the-badge&logo=Apache%20Maven&logoColor=white)

基于 [Embabel Agent 框架](https://github.com/embabel/embabel-agent) 的入门演示 — 用最少代码展示如何提交一个订单请求，并由 Agent 自动完成订单创建、用户校验、订单处理的全流程。

## 演示场景

用户提交一个订单请求，Agent 自动完成：

```
提交请求 → 创建订单 → 校验用户 → 完成处理
```

三个 Action 通过 GOAP 规划器自动编排执行，无需手动控制流程。

## 代码概览

```java
@Agent(description = "订单处理代理")
public class OrderProcessingJava {

    // 条件：订单已创建
    @Condition(cost = 0.1)
    public boolean orderCreated(Order order) { return order != null; }

    // 条件：用户已验证
    @Condition(cost = 0.2)
    public boolean userVerified(User user) { return user != null && user.verified(); }

    // 条件：订单就绪（订单 + 用户都准备好）
    @Condition(cost = 0.3)
    public boolean orderReady(Order order, User user) { return order != null && userVerified(user); }

    // 动作 1：根据用户输入创建订单
    @Action(post = {"orderCreated"})
    public Order createOrder(UserInput userInput, OperationContext context) { ... }

    // 动作 2：校验用户身份
    @Action(post = {"orderReady"})
    public User verifyUser(Order order) { ... }

    // 目标：订单处理完成
    @AchievesGoal(description = "订单已处理完成")
    @Action(pre = {"orderReady"})
    public ProcessedOrder finishOrder(Order order, User user) { ... }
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

测试会启动 Spring Boot 应用，通过 `AgentInvocation` API 提交一个订单请求，验证 Agent 是否正确完成订单处理全流程。

## 执行链路详解

以用户输入 `user-456 我要下单` 为例，GOAP 规划器的完整推理过程：

### 步骤 1：用户输入

用户输入 `user-456 我要下单`，系统将用户输入作为 `UserInput` 对象自动添加到 Blackboard 中，此时 Blackboard 内容为 `[0] UserInput("user-456 我要下单")`，目标设定为"订单已处理完成"。

### 步骤 2：初始规划

规划器开始分析当前 Blackboard 状态（只有 `UserInput`），并检查所有可用的 Action、Condition 和 Goal。规划器优先评估低成本的 Condition：`hasUserInput`（cost=0.0）确认成立。

接着，规划器通过分析 Action 的输入/输出类型依赖关系，自动生成执行计划：`[createOrder → verifyUser → finishOrder]`。

### 步骤 3：执行第一个 Action

规划器选择执行 `createOrder` Action，该 Action 的输入来自 Blackboard[0] 的 `UserInput` 对象。执行后，`createOrder` 输出 `Order("ORDER-123", "user-456")` 对象，该对象被自动添加到 Blackboard。

同时，由于 `post = {"orderCreated"}`，`orderCreated` Condition 被标记为成立。注意：此时 `orderReady` 尚未成立，因为 `User` 还不存在。

此时 Blackboard 内容为 `[0] UserInput, [1] Order`。

### 步骤 4：重规划（状态已改变）

由于 Blackboard 状态发生了变化（新增了 `Order` 对象），规划器触发重规划机制。规划器重新评估 Condition：`orderCreated`（cost=0.1）成立，`hasUserInput`（cost=0.0）仍然成立。

规划器发现 `createOrder` 已执行完成，因此更新 Plan 为：`[verifyUser → finishOrder]`。

### 步骤 5：执行第二个 Action

规划器选择执行 `verifyUser` Action，该 Action 的输入来自 Blackboard[1] 的 `Order` 对象。执行后，`verifyUser` 输出 `User("user-456", true)` 对象，该对象被自动添加到 Blackboard。

同时，由于 `post = {"orderReady"}`，`orderReady` Condition 被标记为成立（此时 `Order` 和 `User` 均已就绪）。

此时 Blackboard 内容为 `[0] UserInput, [1] Order, [2] User`。

### 步骤 6：重规划（检查前置条件）

由于 Blackboard 状态再次发生变化（新增了 `User` 对象），规划器再次触发重规划机制。规划器检查 `finishOrder` 的前置条件 `pre = {"orderReady"}`，评估 `orderReady` Condition（cost=0.3），确认条件已满足，因此更新 Plan 为：`[finishOrder]`。

### 步骤 7：执行第三个 Action（达成 Goal！）

规划器选择执行 `finishOrder` Action，该 Action 的输入来自 Blackboard[1] 的 `Order` 对象和 Blackboard[2] 的 `User` 对象。执行后，`finishOrder` 输出 `ProcessedOrder("ORDER-123")` 对象，该对象被自动添加到 Blackboard。

由于该 Action 带有 `@AchievesGoal` 注解，目标"订单已处理完成"标记为达成！

## 项目结构

```
src/main/java/com/example/embabel/
  EmbabelApplication.java      # Spring Boot 启动类
  OrderProcessingJava.java     # Agent 定义（Domain Model、Condition、Action、Goal）

src/test/java/com/example/embabel/agent/
  OrderProcessingJavaTest.java # E2E 测试：提交订单请求 → 验证处理结果
```

## 技术栈

| 组件 | 技术 |
|------|------|
| 框架 | Spring Boot 3.5.13 |
| Agent 框架 | Embabel 0.3.5 |
| 测试 | Embabel AgentInvocation + JUnit 5 |

## 关键设计原则

> **每个 `@Action(post = ...)` 声明的 postcondition 必须在当前动作执行后真实成立。** 不能声明一个需要后续动作才能满足的条件，否则 GOAP 规划器会检测到 WorldState 不一致。

本例中 `orderReady`（订单 + 用户都就绪）的正确归属是 `verifyUser`，而非 `createOrder`。因为 `createOrder` 执行后仅有 Order，User 尚未创建，此时 `orderReady` 并不成立。

## 许可

本项目基于 Apache 2.0 许可开源 — 详见 [LICENSE](LICENSE) 文件。
