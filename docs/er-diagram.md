# 数据库 ER 图

数据库 `campus_club` 共 15 张表。表之间通过业务字段关联，`schema.sql` 中未声明物理外键约束，下图表示**逻辑关联关系**；除 `user_role`、`dynamic_like` 外，其余表均使用 `deleted` 逻辑删除（`dynamic_like` 取消点赞为物理删除，`user_role` 无删除标记，直接物理删除）。

## 1. ER 图

```mermaid
erDiagram
    USER ||--o{ USER_ROLE : "拥有"
    ROLE ||--o{ USER_ROLE : "被授予"

    CLUB ||--o{ DEPARTMENT : "包含部门"
    CLUB ||--o{ CLUB_MEMBER : "拥有成员"
    USER ||--o{ CLUB_MEMBER : "加入社团"

    CLUB ||--o{ CLUB_JOIN_APPLICATION : "收到申请"
    USER ||--o{ CLUB_JOIN_APPLICATION : "提交申请"

    CLUB ||--o{ ACTIVITY : "举办活动"
    USER ||--o{ ACTIVITY : "担任组织者"
    ACTIVITY ||--o{ ACTIVITY_REGISTRATION : "接受报名"
    USER ||--o{ ACTIVITY_REGISTRATION : "报名活动"

    ACTIVITY ||--o{ ACTIVITY_FUNDING_APPLICATION : "关联活动"
    CLUB ||--o{ ACTIVITY_FUNDING_APPLICATION : "申请社团"
    USER ||--o{ ACTIVITY_FUNDING_APPLICATION : "申请部长"

    CLUB ||--o{ MINISTER_SUCCESSION : "换届社团"
    USER ||--o{ MINISTER_SUCCESSION : "原部长"
    USER ||--o{ MINISTER_SUCCESSION : "推荐候选人"

    CLUB ||--o{ ANNOUNCEMENT : "社团公告"
    USER ||--o{ ANNOUNCEMENT : "发布公告"

    CLUB ||--o{ DYNAMIC : "社团动态"
    USER ||--o{ DYNAMIC : "发布动态"
    DYNAMIC ||--o{ DYNAMIC_LIKE : "被点赞"
    USER ||--o{ DYNAMIC_LIKE : "点赞"
    DYNAMIC ||--o{ DYNAMIC_COMMENT : "被评论"
    USER ||--o{ DYNAMIC_COMMENT : "发表评论"

    USER {
        bigint id PK
        varchar username UK
        varchar password
        tinyint status
        int token_version
        tinyint deleted
    }
    ROLE {
        bigint id PK
        varchar role_code UK
        varchar role_name
    }
    USER_ROLE {
        bigint id PK
        bigint user_id
        bigint role_id
    }
    CLUB {
        bigint id PK
        varchar club_name UK
        varchar category
        bigint president_id
        int member_count
        tinyint status
        tinyint deleted
    }
    DEPARTMENT {
        bigint id PK
        bigint club_id
        varchar dept_name
        bigint parent_id
        tinyint deleted
    }
    CLUB_MEMBER {
        bigint id PK
        bigint club_id
        bigint user_id
        bigint department_id
        varchar position
        tinyint status
    }
    CLUB_JOIN_APPLICATION {
        bigint id PK
        bigint club_id
        bigint user_id
        tinyint status
        bigint reviewer_id
    }
    ACTIVITY {
        bigint id PK
        bigint club_id
        varchar title
        datetime start_time
        datetime end_time
        datetime registration_deadline
        tinyint status
        tinyint approval_status
        bigint organizer_id
        varchar cancel_reason
        tinyint deleted
    }
    ACTIVITY_REGISTRATION {
        bigint id PK
        bigint activity_id
        bigint user_id
        tinyint status
        bigint reviewer_id
    }
    ACTIVITY_FUNDING_APPLICATION {
        bigint id PK
        bigint activity_id
        bigint club_id
        bigint applicant_id
        decimal amount
        tinyint status
        bigint reviewer_id
    }
    MINISTER_SUCCESSION {
        bigint id PK
        bigint club_id
        bigint minister_id
        bigint candidate_id
        tinyint status
        bigint reviewer_id
    }
    ANNOUNCEMENT {
        bigint id PK
        bigint club_id
        varchar title
        tinyint is_top
        bigint publisher_id
        tinyint deleted
    }
    DYNAMIC {
        bigint id PK
        bigint club_id
        bigint user_id
        text content
        varchar images
        int like_count
        int comment_count
        tinyint deleted
    }
    DYNAMIC_LIKE {
        bigint id PK
        bigint dynamic_id
        bigint user_id
    }
    DYNAMIC_COMMENT {
        bigint id PK
        bigint dynamic_id
        bigint user_id
        varchar content
        tinyint deleted
    }
```

## 2. 表说明与主要字段

| 表名 | 作用 | 主要字段 |
|------|------|----------|
| `user` | 用户账号与个人资料 | `id`、`username`（唯一）、`password`（BCrypt）、`nickname`、`real_name`、`gender`、`avatar`、`phone`、`email`、`college`、`major`、`grade`、`status`（0 禁用 / 1 正常）、`token_version`、`last_login_time`、`last_active_time`、`create_time`、`update_time`、`deleted` |
| `role` | 全局角色字典 | `id`、`role_name`、`role_code`（唯一，如 SUPER_ADMIN）、`description`、`create_time`、`update_time`、`deleted` |
| `user_role` | 用户与全局角色的关联 | `id`、`user_id`、`role_id`、`create_time` |
| `club` | 社团信息 | `id`、`club_name`（唯一）、`club_code`、`description`、`logo`、`category`、`advisor`、`president_id`、`member_count`、`status`（0 注销 / 1 正常 / 2 待审核）、`create_time`、`update_time`、`deleted` |
| `department` | 社团下属部门 | `id`、`club_id`、`dept_name`、`description`、`parent_id`（0 表示顶级）、`sort_order`、`create_time`、`update_time`、`deleted` |
| `club_member` | 社团成员与社团职位 | `id`、`club_id`、`user_id`、`department_id`、`position`（president / vice_president / minister / vice_minister / member）、`join_date`、`status`（0 已退出 / 1 在社 / 2 待审核）、`remark`、`create_time`、`update_time`、`deleted`；唯一键 `(club_id, user_id)` |
| `club_join_application` | 入社申请与审批 | `id`、`club_id`、`user_id`、`reason`、`status`（0 待审批 / 1 已通过 / 2 已拒绝）、`reviewer_id`、`review_remark`、`review_time`、`create_time`、`update_time`、`deleted`；索引 `(club_id, status)`、`(user_id, status)` |
| `activity` | 活动信息与审批、生命周期状态 | `id`、`club_id`、`title`、`content`、`cover_image`、`location`、`start_time`、`end_time`、`max_participants`、`current_participants`、`status`（0 已结束 / 1 进行中 / 2 未开始 / 3 已取消）、`organizer_id`、`approval_status`（0 待审批 / 1 已通过 / 2 已拒绝）、`reviewer_id`、`review_time`、`review_remark`、`registration_deadline`、`cancel_reason`、`create_time`、`update_time`、`deleted` |
| `activity_registration` | 活动报名与审核 | `id`、`activity_id`、`user_id`、`status`（0 待审核 / 1 已通过 / 2 已拒绝 / 3 已取消）、`reviewer_id`、`review_time`、`review_remark`、`create_time`、`update_time`、`deleted`；唯一键 `(activity_id, user_id)` |
| `activity_funding_application` | 活动经费申请与审批 | `id`、`activity_id`、`club_id`、`applicant_id`、`amount`、`reason`、`status`（0 待审批 / 1 已通过 / 2 已拒绝）、`reviewer_id`、`review_time`、`review_remark`、`create_time`、`update_time`、`deleted` |
| `minister_succession` | 部长卸任与接任推荐 | `id`、`club_id`、`department_id`、`minister_id`、`candidate_id`、`reason`、`status`（0 待审批 / 1 已通过 / 2 已拒绝）、`reviewer_id`、`review_remark`、`review_time`、`create_time`、`update_time`、`deleted` |
| `announcement` | 全校 / 社团公告 | `id`、`club_id`（NULL 表示全校公告）、`title`、`content`、`is_top`、`publisher_id`、`create_time`、`update_time`、`deleted` |
| `dynamic` | 校园 / 社团动态 | `id`、`club_id`（NULL 表示校园动态）、`user_id`、`content`、`images`（逗号分隔的图片 URL）、`like_count`、`comment_count`、`create_time`、`update_time`、`deleted` |
| `dynamic_like` | 动态点赞（取消点赞物理删除） | `id`、`dynamic_id`、`user_id`、`create_time`；唯一键 `(dynamic_id, user_id)` |
| `dynamic_comment` | 动态评论（逻辑删除） | `id`、`dynamic_id`、`user_id`、`content`（≤500 字）、`create_time`、`update_time`、`deleted`；索引 `(dynamic_id, create_time)` |

## 3. 关系说明

- `user` 与 `role` 通过 `user_role` 多对多；用户可同时拥有多个全局角色。
- `club_member` 同时关联 `club`、`user`、`department`，是成员职位与部门归属的唯一来源；`club.president_id`、`club.member_count` 由同步服务根据在社成员维护。
- `club_join_application` 通过 `(club_id, user_id)` 记录申请历史，被拒绝后可产生多条记录，同一社团同一时间只允许一条待审批记录。
- `activity` 归属于 `club`，`activity_registration` 与 `activity_funding_application` 均以 `activity_id` 关联活动，`current_participants` 只统计审核通过的报名。
- `minister_succession` 同时关联原部长（`minister_id`）与候选人（`candidate_id`），审批通过后交接 `club_member.position`。
- `announcement`、`dynamic` 的 `club_id` 可为 NULL，表示全校公告 / 校园动态。
- `dynamic_like` 与 `dynamic_comment` 通过 `dynamic_id` 关联动态，`dynamic.like_count`、`dynamic.comment_count` 为冗余计数，随点赞/评论原子增减。
