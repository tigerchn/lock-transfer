# lock-transfer

企业级账户资金服务：转账、充值、提现；用户余额 + 幂等单 + 流水；按场景复用的分布式锁注解、`@Transactional`、MyBatis-Plus、Knife4j、`RedisUtil`。

## 能力说明

- **转账**：付款扣减、收款增加，同一事务提交。
- **充值 / 提现**：单边入账或扣款，提现使用 `balance >= amount` 条件更新。
- **余额**：以 `user_account.balance` 为准。
- **幂等**：统一落在 `account_flow`，`request_no + op_type` 唯一；同一请求号内容不一致拒绝。
- **流水**：转账一出一入；充值/提现各一条，用 `op_type` 标记操作类型。
- **分布式锁**：转账/充值/提现共用 Redis 前缀 `account:balance`，同一用户的余额变更互斥。
- **文档**：Knife4j [http://localhost:8080/doc.html](http://localhost:8080/doc.html)（生产环境默认关闭）

## 快速启动

```bash
docker compose up -d
mvn spring-boot:run
```

若 MySQL 数据卷是旧库，执行 `sql/upgrade_v2.sql`（会删除 `transfer_request` / `fund_request`，流水统一到 `account_flow`），或 `docker compose down -v` 后重建。

预置账户：Alice `1001`（10000）、Bob `1002`（5000）、Carol `1003`（8000）。

```bash
curl -X POST http://localhost:8080/api/v1/transfers -H "Content-Type: application/json" -d "{\"requestNo\":\"T202608130001\",\"fromUserId\":1001,\"toUserId\":1002,\"amount\":100.00,\"remark\":\"还款\"}"
curl -X POST http://localhost:8080/api/v1/recharges -H "Content-Type: application/json" -d "{\"requestNo\":\"R202608130001\",\"userId\":1001,\"amount\":200.00,\"remark\":\"银行卡充值\"}"
curl -X POST http://localhost:8080/api/v1/withdrawals -H "Content-Type: application/json" -d "{\"requestNo\":\"W202608130001\",\"userId\":1001,\"amount\":50.00,\"remark\":\"提现到银行卡\"}"
```

## 分布式锁如何按场景复用

最终 Redis key：`{lock.key-prefix}:{scenePrefix}:{bizKey}`。  
转账/充值/提现的 `scenePrefix` 都是 `account:balance`，例如 `lock:account:balance:1001`。

```java
@DistributedLock(scene = LockScene.ACCOUNT_TRANSFER, keys = {"#command.requestNo", "#command.fromUserId", "#command.toUserId"})
public TransferVO transfer(TransferCommand command) { ... }

@DistributedLock(scene = LockScene.ACCOUNT_RECHARGE, keys = "#command.userId")
public FundChangeVO recharge(FundChangeCommand command) { ... }

@DistributedLock(scene = LockScene.ACCOUNT_WITHDRAW, keys = "#command.userId")
public FundChangeVO withdraw(FundChangeCommand command) { ... }
```

锁使用 Redisson 公平锁 + 看门狗，不要用 `RedisUtil` 的 SET NX 代替。

## 资金安全要点

1. 锁在独立 Bean 的 `@Transactional` 外层，提交后再释放。
2. 同一用户的转账、充值、提现共用余额锁，避免流水前后余额记错。
3. 条件更新失败立即回滚；库表有余额非负约束。
4. 同一 `requestNo` 幂等返回；payload 不一致返回 `A1008`。
5. 流水号按实例从 Redis 分配 Snowflake worker，避免多节点碰撞。
6. 金额 `BigDecimal` 固定 2 位小数；限额见 `transfer.max-amount` / `max-recharge-amount` / `max-withdraw-amount`。

## 生产配置

```bash
export SPRING_PROFILES_ACTIVE=prod
export MYSQL_HOST=... MYSQL_USER=... MYSQL_PASSWORD=...
export REDIS_HOST=... REDIS_PASSWORD=...
export APP_API_TOKEN=...
```

| 项 | 说明 |
| --- | --- |
| `APP_API_TOKEN` | 请求头 `X-Api-Token`，prod 必填 |
| `MANAGEMENT_PORT` | 健康检查端口，默认 8081 |
| `id.worker-id` / `id.datacenter-id` | 可选，0-31；不配则 Redis 自动分配 |
| `transfer.max-amount` | 单笔转账限额，默认 100 万 |
| `transfer.max-recharge-amount` | 单笔充值限额，默认 100 万 |
| `transfer.max-withdraw-amount` | 单笔提现限额，默认 100 万 |

生产环境请关闭 Knife4j（prod 已关闭）、Redis/MySQL 使用独立账号与最小权限，并在网关侧做鉴权与限流。
