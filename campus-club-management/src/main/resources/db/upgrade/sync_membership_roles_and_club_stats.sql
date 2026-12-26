-- 成员职位、全局角色和社团统计修复脚本（MySQL 8，可重复执行）
USE campus_club;

START TRANSACTION;

-- 仅重建五种社团角色，SUPER_ADMIN、ADMIN、STUDENT 等其他角色保持不变。
DELETE ur
FROM user_role ur
INNER JOIN role r ON r.id = ur.role_id
WHERE r.role_code IN ('PRESIDENT', 'VICE_PRESIDENT', 'MINISTER', 'VICE_MINISTER', 'MEMBER');

-- 按所有未删除且在社的成员记录恢复角色；不同社团的职位角色可并存。
INSERT INTO user_role (user_id, role_id)
SELECT DISTINCT cm.user_id, r.id
FROM club_member cm
INNER JOIN club c ON c.id = cm.club_id AND c.deleted = 0
INNER JOIN (
    SELECT 'president' AS position, 'PRESIDENT' AS role_code
    UNION ALL SELECT 'vice_president', 'VICE_PRESIDENT'
    UNION ALL SELECT 'minister', 'MINISTER'
    UNION ALL SELECT 'vice_minister', 'VICE_MINISTER'
    UNION ALL SELECT 'member', 'MEMBER'
) position_role ON position_role.position = cm.position
INNER JOIN role r ON r.role_code = position_role.role_code AND r.deleted = 0
WHERE cm.deleted = 0 AND cm.status = 1;

-- 最终没有任何角色的未删除用户补充 STUDENT。
INSERT INTO user_role (user_id, role_id)
SELECT u.id, r.id
FROM user u
INNER JOIN role r ON r.role_code = 'STUDENT' AND r.deleted = 0
LEFT JOIN user_role ur ON ur.user_id = u.id
WHERE u.deleted = 0 AND ur.id IS NULL;

-- 重算全部未删除社团的在职成员数。
UPDATE club c
LEFT JOIN (
    SELECT club_id, COUNT(*) AS active_member_count
    FROM club_member
    WHERE deleted = 0 AND status = 1
    GROUP BY club_id
) member_stats ON member_stats.club_id = c.id
SET c.member_count = COALESCE(member_stats.active_member_count, 0)
WHERE c.deleted = 0;

-- 社长指向成员记录 ID 最小的在职 president；没有在职社长时置空。
UPDATE club c
LEFT JOIN (
    SELECT cm.club_id, cm.user_id
    FROM club_member cm
    INNER JOIN (
        SELECT club_id, MIN(id) AS first_member_id
        FROM club_member
        WHERE deleted = 0 AND status = 1 AND position = 'president'
        GROUP BY club_id
    ) first_president ON first_president.first_member_id = cm.id
) president_stats ON president_stats.club_id = c.id
SET c.president_id = president_stats.user_id
WHERE c.deleted = 0;

COMMIT;
