-- =============================================
-- 用户表增加 token_version 字段，用于 Token 主动失效
-- 可重复执行：字段已存在时跳过
-- =============================================

SET @col_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'user'
      AND COLUMN_NAME = 'token_version'
);

SET @ddl := IF(
    @col_exists = 0,
    'ALTER TABLE `user` ADD COLUMN `token_version` INT NOT NULL DEFAULT 0 COMMENT ''Token版本号，递增后旧Token失效''',
    'SELECT 1'
);

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 兼容历史数据：空值归零
UPDATE `user` SET `token_version` = 0 WHERE `token_version` IS NULL;
