# 测试报告

## 1. 测试环境

| 项目 | 说明 |
|------|------|
| 操作系统 | Windows（本地开发）/ Ubuntu（GitHub Actions） |
| JDK | 21 |
| 构建工具 | Maven 3.9+ |
| 数据库 | MySQL 8（本地 `localhost:3306/campus_club`；CI 使用 MySQL 8 service 容器） |
| 测试框架 | JUnit 5 + Spring Boot Test + MockMvc |
| 前端 | Node.js 18+、Vite 构建校验 |

测试配置通过本地 `application.yml`（不提交）或环境变量 `DB_PASSWORD`、`JWT_SECRET` 提供；CI 中由 workflow 注入一次性测试值。

## 2. 测试命令

```bash
# 后端全部测试
cd campus-club-management
mvn -B test

# 前端构建校验
cd frontend
npm ci
npm run build
```

## 3. 测试结果

后端共 **58 个测试全部通过**：

```
Tests run: 58, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

| 测试类 | 用例数 | 关注点 |
|--------|--------|--------|
| `CampusClubManagementApplicationTests` | 1 | Spring 上下文加载 |
| `TokenInvalidationTest` | 4 | 登出 / 禁用 / 改密后旧 Token 失效、密码规则 |
| `SecurityAndValidationTest` | 4 | 未登录 401、越权 403、参数校验 400 |
| `ServerFieldProtectionTest` | 3 | 请求 DTO 忽略服务端字段（计数、删除标记、密码、状态、审批字段） |
| `MembershipSyncTest` | 2 | 成员职位变更后的全局角色同步、社团成员数与社长同步 |
| `PublishPermissionTest` | 2 | 公告与动态发布权限、发布人服务端强制 |
| `ActivityApprovalTest` | 1 | 活动审批链路与报名满员 |
| `ActivityLifecycleTest` | 6 | 活动状态自动计算与定时刷新、报名截止、取消活动、取消报名 |
| `FundingDashboardTest` | 4 | 经费状态筛选、`/my` 分页、首页统计权限 |
| `DashboardChartsTest` | 5 | 图表统计权限隔离、趋势固定 6 点、统计准确性 |
| `JoinApplicationTest` | 11 | 入社申请提交/重复/审批/重新申请/权限/重复审批 |
| `DynamicInteractionTest` | 6 | 点赞与计数、评论新增/删除/权限、编辑权限、删除清理关联数据 |
| `FileUploadTest` | 4 | 合法 PNG 上传、非法类型拒绝、未登录 401、静态访问 |
| `UserManagementScopeTest` | 5 | 超级管理员用户管理范围与其他角色权限不变 |

## 4. 按模块的覆盖说明

| 模块 | 覆盖内容 |
|------|----------|
| Token 失效与改密 | 登出、禁用账号、修改密码后旧 Token 返回 401；旧密码登录失败、新密码可用；改密参数校验 |
| 权限与反向验证 | 未登录访问 401；学生创建社团 403；社长越社团操作 403；超级管理员不能操作其他超级管理员 |
| 成员同步 | 职位调整后 `user_role` 与 `club_member` 一致；全部退出后仅保留学生角色；`member_count` / `president_id` 正确 |
| 发布权限 | 全校公告/动态仅管理员；社团公告/动态仅本社团管理职位；伪造发布人、计数被服务端覆盖 |
| 活动审批与报名 | 部长创建默认待审批、审批前不可见；审批通过后可报名；满员时拒绝且人数不超额 |
| 活动生命周期 | 按时间自动计算状态、定时刷新、报名截止前后差异、取消活动权限与状态、取消报名减人数、重新报名、已取消/已结束不可编辑与报名 |
| 经费与首页 | 经费状态筛选与非法状态提示、`/my` 分页、学生看不到全局用户统计、管理员统计与数据库一致 |
| 动态互动 | 点赞/取消与计数、重复点赞不重复加计数、按用户返回 `liked`、评论列表排序与计数、越权删除评论被拒、删除动态清理点赞与评论 |
| 文件上传 | 合法 PNG 返回 URL 与 UUID 文件名、非法扩展名/伪造图片被拒、未登录 401、静态地址可访问 |
| 入社申请 | 提交、重复申请拦截、已是成员不可申请、审批通过创建成员并同步角色、拒绝后可重新申请、无权限查看/审批、重复审批、不能审批自己 |
| 图表统计 | 学生结构完整且无经费数据、仅超级管理员可见经费统计（管理员与普通用户看不到）、近 6 个月趋势固定 6 点、报名数据仅本人、类别与状态统计准确 |
| 超级管理员用户范围 | 可见并管理所有非超级管理员用户，仍不可见/不可操作其他超级管理员；管理员与社长原有范围不变 |

## 5. 测试机制

- 所有集成测试继承 `AbstractIntegrationTest`：`@SpringBootTest + @AutoConfigureMockMvc + @Transactional`，MockMvc 请求在同一线程与事务内执行，用例结束自动回滚，**不会污染开发库**。
- 测试数据（用户、社团、成员、活动、报名、经费、评论等）均在用例内自建，不依赖演示库中被手工修改的角色/职位状态。
- 测试**不执行 `schema.sql`**，因此不会清空开发库；数据库表结构需提前初始化。
- 文件上传测试通过 `@TestPropertySource` 将上传目录指向 `target/test-uploads`，不污染项目目录。
- GitHub Actions（`.github/workflows/ci.yml`）使用 MySQL 8 service、JDK 21 与 Node 20：复制 `application.yml.example`、执行 `schema.sql` 与 `data.sql`、运行 `mvn -B test`，并执行前端 `npm ci && npm run build`。

## 6. 手动验证清单

| # | 场景 | 操作要点 | 预期 |
|---|------|----------|------|
| 1 | 登录 | 使用 `admin` / `123456` 登录 | 进入首页，显示统计卡片与 4 个图表 |
| 2 | 申请入社 | 普通账号进入社团详情 → 申请加入 | 状态显示“审批中”，重复申请被拦截 |
| 3 | 活动报名与取消 | 学生报名未开始的活动 → 取消报名 | 报名后为待审核，取消后状态为已取消且人数不异常 |
| 4 | 取消活动 | 社团管理者在活动列表取消活动并填写原因 | 活动状态变为已取消，详情显示取消原因，学生无法报名 |
| 5 | 上传图片 | 个人中心更换头像、社团 Logo、活动封面、动态多图 | 上传成功回显，超 5MB 或非图片格式被拒绝 |
| 6 | 动态点赞评论 | 点赞/取消点赞、发表评论、删除自己的评论 | 计数实时变化，越权删除按钮不显示 |
| 7 | 超级管理员用户管理 | 用户管理页查看、编辑、禁用、删除普通用户 | 可见所有非超级管理员用户；操作另一个超级管理员被拒绝 |

> 本报告不提供代码覆盖率百分比；如需覆盖率数据，可在本地执行 `mvn test jacoco:report` 后查看。
