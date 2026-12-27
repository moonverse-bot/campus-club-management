# 系统架构说明

本文档描述大学生社团管理系统的整体架构、功能模块、权限模型与核心业务流程。

## 1. 总体架构

```mermaid
flowchart LR
    Browser["浏览器<br/>Vue 3 单页应用"]
    Frontend["前端工程<br/>Vue 3 + Vite + Element Plus<br/>Pinia 状态管理 + Vue Router"]
    Axios["Axios 请求层<br/>统一携带 JWT / 统一错误提示"]

    subgraph Backend["Spring Boot 3.3 后端（context-path=/api）"]
        direction TB
        Interceptor["JwtInterceptor<br/>解析 Token / 校验 token_version"]
        Controller["Controller 层<br/>参数校验 @Valid · Result 统一响应"]
        Service["Service 层<br/>业务规则 · 事务 · PermissionChecker 权限组件"]
        Scheduler["ActivityStatusScheduler<br/>每分钟刷新活动状态"]
        Storage["文件存储<br/>app.upload.dir（默认 ./uploads）"]
        Mapper["Mapper 层<br/>MyBatis Plus · 逻辑删除 · 分页 maxLimit=100"]
    end

    MySQL[("MySQL 8<br/>campus_club")]
    CI["GitHub Actions<br/>MySQL 8 service · JDK 21 · Node 20"]

    Browser --> Frontend --> Axios --> Interceptor --> Controller --> Service --> Mapper --> MySQL
    Scheduler --> Service
    Controller --> Storage
    Storage -. "/uploads/** 静态映射<br/>跳过 JWT 拦截" .-> Browser
    CI -. "mvn test + npm run build" .-> Backend
```

说明：

- 所有 `/api/**` 请求（除登录、注册、Swagger、`/uploads/**` 等白名单）都会先经过 `JwtInterceptor`，校验通过后将用户 ID 写入 `UserContext`。
- 文件上传保存到 `app.upload.dir` 指定的本地目录，`/uploads/**` 通过静态资源映射直接对外提供访问。
- `ActivityStatusScheduler` 由启动类的 `@EnableScheduling` 开启，每分钟调用 `ActivityService.refreshActivityStatuses()` 刷新活动状态。
- CI 在 GitHub Actions 中使用 MySQL 8 service 跑后端测试，并用 Node 20 构建前端。

## 2. 功能模块

> 图中为 9 个核心业务模块；登录认证、个人中心、首页统计（统计卡片与 ECharts 图表）属于基础支撑功能。

```mermaid
flowchart TB
    System["大学生社团管理系统"]
    M1["用户与权限"]
    M2["社团与部门"]
    M3["社团成员"]
    M4["入社申请"]
    M5["活动管理"]
    M6["经费申请"]
    M7["部长换届"]
    M8["公告"]
    M9["动态社区"]

    System --> M1
    System --> M2
    System --> M3
    System --> M4
    System --> M5
    System --> M6
    System --> M7
    System --> M8
    System --> M9

    M5 --> A1["活动生命周期"]
    M5 --> A2["活动审批"]
    M5 --> A3["活动报名与审核"]
    M9 --> D1["动态发布与编辑"]
    M9 --> D2["点赞"]
    M9 --> D3["评论"]
```

## 3. 两级权限模型

系统同时存在两套角色：**全局角色**（`user_role` 表）与**社团职位**（`club_member.position`），二者共同决定可执行的操作。

### 3.1 全局角色

| 角色编码 | 名称 | 等级 | 说明 |
|----------|------|------|------|
| `SUPER_ADMIN` | 超级管理员 | 100 | 可管理所有非超级管理员用户；活动仅查看、审批、取消、删除，不能新增/编辑，不能审核活动报名；不能操作其他超级管理员 |
| `ADMIN` | 管理员 | 90 | 可管理低于自己的用户、发布全校公告与动态 |
| `PRESIDENT` | 社长 | 80 | 管理本社团事务 |
| `VICE_PRESIDENT` | 副社长 | 70 | 协助管理本社团事务 |
| `MINISTER` | 部长 | 60 | 管理本社团活动、经费申请、入社审批与社团成员 |
| `VICE_MINISTER` | 副部长 | 50 | 不能管理社团成员（成员列表/添加/编辑/移除由社长、副社长、部长和系统管理员操作）；可在本社团的用户管理中管理职位低于自己的用户 |
| `MEMBER` | 成员 | 40 | 社团成员 |
| `STUDENT` | 学生 | 30 | 普通用户 |

用户管理遵循「不能管理同级或上级用户」；超级管理员的数据范围是全部低于 SUPER_ADMIN 的角色，管理员及以下角色按等级与社团范围收敛。

### 3.2 社团职位

`club_member.position` 取值：`president`（社长）、`vice_president`（副社长）、`minister`（部长）、`vice_minister`（副部长）、`member`（成员）。

社团维度的操作由「是否本社团 + 职位等级」决定，系统管理员可跨社团管理。各类操作的具体要求：

- **社团成员管理**（成员列表、按学号添加、职位调整、移除）：仅 `president` / `vice_president` / `minister` 与系统管理员可操作，`vice_minister` 不能管理社团成员。
- **用户管理**：副部长（`vice_minister`）可在本社团范围内管理职位低于自己的用户账号（如普通成员），但不能调整社团职位。
- **活动创建**：由本社团部长发起，默认待审批，超级管理员审批通过后生效。
- **活动报名审核**：仅由该活动所属社团的部长操作；`president` / `vice_president` / `minister` 与系统管理员可取消本社团活动。
- **经费申请**：仅本社团 `minister` 可发起，超级管理员审批。
- **入社审批**：系统管理员或本社团 `president` / `vice_president` / `minister` 审批。

### 3.3 角色同步

```mermaid
flowchart LR
    A["成员新增 / 职位变更 / 移除<br/>换届交接 / 用户删除"]
    B["MembershipRoleSyncService"]
    C["user_role 全局角色"]
    D["club_member 社团职位"]
    E["club.member_count / club.president_id"]

    A --> B
    D --> B
    B --> C
    B --> E
```

`MembershipRoleSyncService` 统一维护三者一致性：

- `syncUserRoles(userId)`：读取用户当前全部**在职**社团职位，为每个职位分别添加对应的全局角色（如同时担任社长与部长时，同时拥有 `PRESIDENT` 和 `MINISTER`，用户可拥有多个社团角色）；已不再拥有的社团角色会被移除；`ADMIN`、`SUPER_ADMIN`、`STUDENT` 等非社团角色保留不受影响；当用户最终没有任何角色时补上 `STUDENT`。
- `syncClub(clubId)`：重算 `club.member_count`（在社成员数）与 `club.president_id`（当前社长，无在职社长时置空）。

所有成员新增、职位调整、移除、换届、删除用户的操作都会触发同步，避免数据不一致。

## 4. 核心流程

### 4.1 入社申请审批

```mermaid
sequenceDiagram
    participant S as 学生
    participant C as 社团管理者/管理员
    participant API as 后端
    participant DB as MySQL

    S->>API: POST /join-applications（clubId + reason）
    API->>DB: 校验社团存在且 status=1、非在社成员、无其他待审批申请
    API->>DB: 写入 club_join_application（status=0）
    C->>API: GET /join-applications/club/{clubId}（分页/状态筛选）
    C->>API: PUT /join-applications/{id}/review（status=1/2）
    alt 通过
        API->>DB: 条件更新 status=0 → 1
        API->>API: 调用 ClubMemberService.add（position=member）
        API->>DB: 同步 user_role 与 club 统计
    else 拒绝
        API->>DB: 仅更新审批信息，学生可重新申请（新记录）
    end
```

审批采用「带 `status=0` 条件更新」防止并发重复处理；不能审批自己提交的申请。

### 4.2 活动生命周期与报名

```mermaid
flowchart TD
    A["部长创建活动<br/>approval_status=0（待审批）"] --> B{"超级管理员审批"}
    B -- 拒绝 --> C["approval_status=2<br/>可修改后重新提交"]
    B -- 通过 --> D["approval_status=1<br/>公开展示"]
    D --> E["ActivityStatusScheduler 每分钟刷新"]
    E --> F{"当前时间与开始/结束时间"}
    F -- 早于开始 --> G["status=2 未开始<br/>可报名"]
    F -- 开始~结束 --> H["status=1 进行中"]
    F -- 晚于结束 --> I["status=0 已结束"]
    D --> J["取消活动<br/>status=3 + cancel_reason"]
    G --> K["学生报名（status=0 待审核）"]
    K --> L["部长审核"]
    L -- 通过 --> M["status=1 已通过<br/>current_participants+1（满员拦截）"]
    L -- 拒绝 --> N["status=2 已拒绝<br/>可重新报名"]
    M --> O["未开始时可取消报名<br/>status=3 已取消，人数-1"]
```

报名条件：活动已审批通过、状态为未开始、当前时间早于报名截止时间（未设置则按开始时间），且本人报名不是「待审核 / 已通过」。已结束或已取消的活动不能再报名，也不能通过待审核报名。

### 4.3 动态点赞与评论

```mermaid
sequenceDiagram
    participant U as 用户
    participant API as 后端
    participant DB as MySQL

    U->>API: POST /dynamics/{id}/like
    API->>DB: 查询 dynamic_like（dynamic_id + user_id 唯一）
    alt 未点赞
        API->>DB: 插入点赞记录 + like_count+1
    else 已点赞
        API->>DB: 物理删除点赞记录 + like_count-1（不会减成负数）
    end
    API-->>U: {liked, likeCount}

    U->>API: POST /dynamics/{id}/comments
    API->>DB: 校验内容并插入 dynamic_comment + comment_count+1
    U->>API: DELETE /dynamics/comments/{commentId}
    API->>API: 校验<br/>评论作者 / 动态作者 / 系统管理员
    API->>DB: 逻辑删除评论 + comment_count-1
```

动态分页与详情返回 `DynamicVO`，其中 `liked` 按当前用户批量查询，不同用户看到各自的点赞状态；删除动态时在同一事务内物理删除点赞、逻辑删除评论，避免孤立数据。

## 5. 安全设计

| 安全点 | 实现 |
|--------|------|
| 密码存储 | BCrypt 加盐哈希，登录仅支持 BCrypt，非 BCrypt 旧密码提示联系管理员重置 |
| 身份认证 | JWT 携带 `ver` 声明对应 `user.token_version`，拦截器每次校验用户存在、`status=1`、版本一致 |
| Token 主动失效 | 登出、禁用账号、修改密码时原子递增 `token_version`，旧 Token 立即返回 401 |
| 越权防护 | `PermissionChecker` + 全局角色等级 + 社团职位双重校验；服务端强制控制发布人、归属、计数字段 |
| 跨域 | CORS 白名单 `CORS_ALLOWED_ORIGINS`，默认仅 `http://localhost:5173` |
| 参数校验 | 请求使用 DTO + `@Valid`，全局异常处理器统一返回业务提示；分页 `maxLimit=100` |
| 上传安全 | 校验扩展名、Content-Type、`ImageIO` 真实图片，UUID 重命名，限制 5MB，拒绝 SVG/HTML/脚本 |
| 敏感配置 | `application.yml` 不入库，`JWT_SECRET` 启动强校验（≥32 字节），CI 使用一次性测试值 |
