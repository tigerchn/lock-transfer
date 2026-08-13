-- 已有库升级（init.sql 仅在 MySQL 数据卷首次初始化时执行）
USE lock_transfer;

ALTER TABLE user_account DROP INDEX IF EXISTS idx_status;
ALTER TABLE user_account DROP COLUMN IF EXISTS version;
ALTER TABLE user_account DROP COLUMN IF EXISTS frozen_balance;
ALTER TABLE user_account DROP COLUMN IF EXISTS status;

-- 去掉流水对转账单的外键
SET @fk_exists := (
    SELECT COUNT(*)
      FROM information_schema.TABLE_CONSTRAINTS
     WHERE CONSTRAINT_SCHEMA = DATABASE()
       AND TABLE_NAME = 'account_flow'
       AND CONSTRAINT_NAME = 'fk_flow_request'
       AND CONSTRAINT_TYPE = 'FOREIGN KEY'
);
SET @drop_fk_sql := IF(@fk_exists > 0,
    'ALTER TABLE account_flow DROP FOREIGN KEY fk_flow_request',
    'SELECT 1');
PREPARE drop_fk_stmt FROM @drop_fk_sql;
EXECUTE drop_fk_stmt;
DEALLOCATE PREPARE drop_fk_stmt;

-- flow_type 重命名为 op_type
SET @has_flow_type := (
    SELECT COUNT(*)
      FROM information_schema.COLUMNS
     WHERE TABLE_SCHEMA = DATABASE()
       AND TABLE_NAME = 'account_flow'
       AND COLUMN_NAME = 'flow_type'
);
SET @rename_sql := IF(@has_flow_type > 0,
    'ALTER TABLE account_flow CHANGE COLUMN flow_type op_type VARCHAR(32) NOT NULL COMMENT ''TRANSFER_OUT / TRANSFER_IN / RECHARGE / WITHDRAW''',
    'SELECT 1');
PREPARE rename_stmt FROM @rename_sql;
EXECUTE rename_stmt;
DEALLOCATE PREPARE rename_stmt;

ALTER TABLE account_flow DROP COLUMN IF EXISTS biz_type;

-- 幂等改为 request_no + op_type
SET @old_uk := (
    SELECT COUNT(*)
      FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE()
       AND TABLE_NAME = 'account_flow'
       AND INDEX_NAME = 'uk_request_user_type'
);
SET @drop_uk_sql := IF(@old_uk > 0,
    'ALTER TABLE account_flow DROP INDEX uk_request_user_type',
    'SELECT 1');
PREPARE drop_uk_stmt FROM @drop_uk_sql;
EXECUTE drop_uk_stmt;
DEALLOCATE PREPARE drop_uk_stmt;

SET @new_uk := (
    SELECT COUNT(*)
      FROM information_schema.STATISTICS
     WHERE TABLE_SCHEMA = DATABASE()
       AND TABLE_NAME = 'account_flow'
       AND INDEX_NAME = 'uk_request_op'
);
SET @add_uk_sql := IF(@new_uk = 0,
    'ALTER TABLE account_flow ADD UNIQUE KEY uk_request_op (request_no, op_type)',
    'SELECT 1');
PREPARE add_uk_stmt FROM @add_uk_sql;
EXECUTE add_uk_stmt;
DEALLOCATE PREPARE add_uk_stmt;

DROP TABLE IF EXISTS fund_request;
DROP TABLE IF EXISTS transfer_request;
