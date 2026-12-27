-- =============================================
-- 动态点赞与评论
-- 可重复执行：表已存在时跳过
-- 执行后会按实际记录重算 dynamic 表的点赞数/评论数
-- =============================================

CREATE TABLE IF NOT EXISTS `dynamic_like` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `dynamic_id` BIGINT NOT NULL COMMENT '动态ID',
    `user_id` BIGINT NOT NULL COMMENT '点赞用户ID',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '点赞时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dynamic_user` (`dynamic_id`, `user_id`),
    KEY `idx_user_id` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动态点赞表';

CREATE TABLE IF NOT EXISTS `dynamic_comment` (
    `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    `dynamic_id` BIGINT NOT NULL COMMENT '动态ID',
    `user_id` BIGINT NOT NULL COMMENT '评论用户ID',
    `content` VARCHAR(500) NOT NULL COMMENT '评论内容',
    `create_time` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `update_time` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    `deleted` TINYINT DEFAULT 0 COMMENT '逻辑删除',
    PRIMARY KEY (`id`),
    KEY `idx_dynamic_time` (`dynamic_id`, `create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='动态评论表';

-- 按真实点赞/评论记录重算计数，清除没有对应记录的假计数
UPDATE `dynamic` d
LEFT JOIN (
    SELECT `dynamic_id`, COUNT(*) AS cnt
    FROM `dynamic_like`
    GROUP BY `dynamic_id`
) l ON l.`dynamic_id` = d.`id`
LEFT JOIN (
    SELECT `dynamic_id`, COUNT(*) AS cnt
    FROM `dynamic_comment`
    WHERE `deleted` = 0
    GROUP BY `dynamic_id`
) c ON c.`dynamic_id` = d.`id`
SET d.`like_count` = IFNULL(l.cnt, 0),
    d.`comment_count` = IFNULL(c.cnt, 0);
