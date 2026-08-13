-- lock_transfer schema (MySQL 8+)
CREATE DATABASE IF NOT EXISTS lock_transfer
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

USE lock_transfer;

CREATE TABLE IF NOT EXISTS user_account (
    id              BIGINT          NOT NULL AUTO_INCREMENT COMMENT '用户ID',
    user_no         VARCHAR(32)     NOT NULL COMMENT '用户编号',
    username        VARCHAR(64)     NOT NULL COMMENT '用户名',
    balance         DECIMAL(19, 2)  NOT NULL DEFAULT 0.00 COMMENT '可用余额',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_no (user_no),
    CONSTRAINT chk_balance_non_negative CHECK (balance >= 0)
) ENGINE = InnoDB COMMENT = '用户账户';

-- 用户流水明细：转账产生一出一入两条，充值/提现各一条；request_no + op_type 幂等
CREATE TABLE IF NOT EXISTS account_flow (
    id               BIGINT          NOT NULL AUTO_INCREMENT,
    flow_no          VARCHAR(64)     NOT NULL COMMENT '流水号',
    request_no       VARCHAR(64)     NOT NULL COMMENT '业务请求号',
    user_id          BIGINT          NOT NULL COMMENT '本方用户ID',
    opposite_user_id BIGINT          NULL COMMENT '对方用户ID，充值/提现为空',
    op_type          VARCHAR(32)     NOT NULL COMMENT 'TRANSFER_OUT / TRANSFER_IN / RECHARGE / WITHDRAW',
    amount           DECIMAL(19, 2)  NOT NULL COMMENT '发生额，恒为正',
    balance_before   DECIMAL(19, 2)  NOT NULL COMMENT '变动前余额',
    balance_after    DECIMAL(19, 2)  NOT NULL COMMENT '变动后余额',
    remark           VARCHAR(256)    NULL,
    created_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_flow_no (flow_no),
    UNIQUE KEY uk_request_op (request_no, op_type),
    KEY idx_user_created (user_id, created_at),
    KEY idx_request_no (request_no),
    CONSTRAINT chk_flow_amount CHECK (amount > 0)
) ENGINE = InnoDB COMMENT = '用户流水明细';

INSERT INTO user_account (id, user_no, username, balance)
VALUES (1001, 'U1001', 'Alice', 10000.00),
       (1002, 'U1002', 'Bob', 5000.00),
       (1003, 'U1003', 'Carol', 8000.00)
ON DUPLICATE KEY UPDATE username = VALUES(username);
