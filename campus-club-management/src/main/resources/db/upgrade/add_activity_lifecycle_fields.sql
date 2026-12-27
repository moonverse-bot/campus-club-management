-- =============================================
-- 活动生命周期字段：报名截止时间、活动取消原因
-- 可重复执行：字段已存在时跳过
-- =============================================

SET @col_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'activity'
      AND COLUMN_NAME = 'registration_deadline'
);

SET @ddl := IF(
    @col_exists = 0,
    'ALTER TABLE `activity` ADD COLUMN `registration_deadline` DATETIME DEFAULT NULL COMMENT ''报名截止时间，为空时按开始时间处理'' AFTER `end_time`',
    'SELECT 1'
);

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @col_exists := (
    SELECT COUNT(*)
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'activity'
      AND COLUMN_NAME = 'cancel_reason'
);

SET @ddl := IF(
    @col_exists = 0,
    'ALTER TABLE `activity` ADD COLUMN `cancel_reason` VARCHAR(500) DEFAULT NULL COMMENT ''活动取消原因'' AFTER `status`',
    'SELECT 1'
);

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 初始化已有活动的状态：已取消(3)保持不变，时间缺失的跳过
UPDATE `activity`
SET `status` = CASE
    WHEN NOW() < `start_time` THEN 2
    WHEN NOW() > `end_time` THEN 0
    ELSE 1
END
WHERE `deleted` = 0
  AND `status` <> 3
  AND `start_time` IS NOT NULL
  AND `end_time` IS NOT NULL;
