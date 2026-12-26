-- =============================================
-- 新增入社申请表（club_join_application）
-- 可重复执行：表已存在时跳过
-- =============================================

CREATE TABLE IF NOT EXISTS `club_join_application` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `club_id` BIGINT NOT NULL COMMENT '申请加入的社团ID',
    `user_id` BIGINT NOT NULL COMMENT '申请人用户ID',
    `reason` VARCHAR(500) DEFAULT NULL COMMENT '申请理由',
    `status` TINYINT NOT NULL DEFAULT 0 COMMENT '状态：0-待审批，1-已通过，2-已拒绝',
    `reviewer_id` BIGINT DEFAULT NULL COMMENT '审批人用户ID',
    `review_remark` VARCHAR(500) DEFAULT NULL COMMENT '审批意见',
    `review_time` DATETIME DEFAULT NULL COMMENT '审批时间',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_club_status` (`club_id`, `status`),
    KEY `idx_user_status` (`user_id`, `status`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='入社申请表';
