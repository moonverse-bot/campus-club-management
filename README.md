# 大学生社团管理系统

基于 Spring Boot 3 + Vue 3 + MySQL 的大学生社团管理系统，覆盖社团、成员、活动、活动审批、活动报名、经费申请审批、部长换届、公告与校园动态等业务流程。

## 技术栈

| 层 | 技术 |
|----|------|
| 后端 | Spring Boot 3.3、MyBatis Plus、MySQL 8、JWT、BCrypt、SpringDoc OpenAPI |
| 前端 | Vue 3、Vite、Element Plus、Pinia、Vue Router、ECharts |
| 测试 | JUnit 5、Spring Boot Test、MockMvc |
| 构建与 CI | Maven、npm、GitHub Actions |

## 环境要求

- **JDK 21**
- **Maven 3.6+**
- **Node.js 18+**
- **MySQL 8.0+**

## 快速开始

### 1. 克隆并配置

```bash
git clone <仓库地址>
cd 大学生社团管理系统
```

后端的本地配置 `application.yml` 含数据库密码与 JWT 密钥，**不纳入 Git**。克隆后请从模板复制并填写：

```bash
copy campus-club-management\src\main\resources\application.yml.example ^
     campus-club-management\src\main\resources\application.yml
```

编辑 `application.yml`，修改数据库连接信息与 JWT 密钥（也可通过环境变量 `DB_PASSWORD`、`JWT_SECRET` 注入）。

> **JWT_SECRET 必须设置**：密钥需为至少 32 字节的随机字符串，且不能使用示例占位符。
> 未设置、过短或仍为占位符时，应用会**直接启动失败**并提示具体原因。
> 生成示例：`openssl rand -base64 48`，然后 `export JWT_SECRET=<生成的值>`（Windows 用 `set JWT_SECRET=...`）。

### 2. 初始化数据库

创建数据库 `campus_club`，然后依次执行 `src/main/resources/db/schema.sql`（建表）与 `data.sql`（演示数据）：

```bash
mysql -u root -p < campus-club-management\src\main\resources\db\schema.sql
mysql -u root -p campus_club < campus-club-management\src\main\resources\db\data.sql
```

> **注意**：`schema.sql` 使用 `DROP TABLE IF EXISTS` 重建表，执行会清空当前库中的全部业务数据，执行前请先备份。
> 在 **Windows PowerShell** 中 `<` 不是重定向符号，请改用交互式方式或 `-e` 参数：

```powershell
# 方式一：进入 mysql 交互式终端后执行 source
mysql -u root -p
# 在 mysql> 提示符下执行（路径按实际调整）
source D:/path/to/campus-club-management/src/main/resources/db/schema.sql
source D:/path/to/campus-club-management/src/main/resources/db/data.sql

# 方式二：使用 -e 参数
mysql -u root -p -e "source D:/path/to/campus-club-management/src/main/resources/db/schema.sql"
```

已存在的旧库升级时，执行 `db/upgrade/` 下的增量脚本（均为可重复执行）：

| 脚本 | 作用 |
|------|------|
| `add_user_token_version.sql` | 用户表增加 `token_version` |
| `sync_membership_roles_and_club_stats.sql` | 同步成员角色与社团统计 |
| `add_club_join_application.sql` | 新增入社申请表 |
| `add_activity_lifecycle_fields.sql` | 活动表增加报名截止时间、取消原因并按时间初始化状态 |
| `add_dynamic_interactions.sql` | 新增点赞/评论表并重算计数 |

> 演示账号密码均为 `123456`，使用 BCrypt 加盐哈希存储。

### 3. 启动后端

```bash
cd campus-club-management
mvn spring-boot:run
```

后端启动在 `http://localhost:8080/api`。接口文档（Swagger UI）：`http://localhost:8080/api/swagger-ui.html`。

### 4. 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端启动在 `http://localhost:5173`。

## 配置说明（Profile 与跨域）

基础配置（数据源、MyBatis Plus、JWT、CORS）在 `application.yml`，环境差异放在独立 profile 文件中：

| Profile | 文件 | 说明 |
|---------|------|------|
| `dev`（默认） | `application-dev.yml` | 输出 SQL 日志（StdOutImpl），项目包 debug 日志，开放 Swagger |
| `prod` | `application-prod.yml` | 关闭 SQL 日志，日志级别 info/warn，关闭 `/v3/api-docs` 与 Swagger UI |

切换方式：

```bash
# 开发（默认无需指定）
mvn spring-boot:run

# 生产
export SPRING_PROFILES_ACTIVE=prod
java -jar campus-club-management-0.0.1-SNAPSHOT.jar
```

跨域使用白名单，默认只允许 `http://localhost:5173`，多个来源用英文逗号分隔：

```bash
export CORS_ALLOWED_ORIGINS=https://club.example.com,https://admin.example.com
```

### 文件上传

图片上传保存到本地目录，由 `app.upload.dir` 配置，默认 `./uploads`，可用环境变量 `UPLOAD_DIR` 覆盖：

```bash
export UPLOAD_DIR=/data/campus-club/uploads
```

- 上传目录按 `yyyyMMdd` 分子目录存放，文件名为 UUID，不使用原始文件名；
- 单文件上限 **5MB**，单次请求上限 **20MB**（`spring.servlet.multipart`）；
- 仅允许 **jpg / jpeg / png / gif**，同时校验扩展名、Content-Type 与真实图片内容，拒绝 SVG、HTML、脚本等类型；
- 上传接口 `POST /files/upload` 需登录，返回带 context-path 的相对地址（如 `/api/uploads/20261227/xxx.png`）；
- `/uploads/**` 静态资源映射到上传目录并跳过 JWT 拦截，可直接用于 `<img>` 展示；
- `uploads/` 已加入 `.gitignore`，不会提交到仓库。

## 本地测试

前置条件：

1. 本机已安装 MySQL 8 并可连接；
2. 已执行 `db/schema.sql` 与 `db/data.sql` 初始化 `campus_club` 库；
3. 已按上文配置 `application.yml` 或环境变量 `DB_PASSWORD`、`JWT_SECRET`。

运行：

```bash
cd campus-club-management
mvn test
```

测试说明：

- 当前后端测试共 **58 个**，全部通过；
- 测试**不会执行 `schema.sql`**，不会清空开发库；
- 所有写库用例使用 `@SpringBootTest + @Transactional`，用例结束自动回滚；
- 用例数据（用户、社团、成员、活动等）全部在测试内自建，不依赖演示库中被手工修改过的角色/职位状态。

前端检查：

```bash
cd frontend
npm ci
npm run build
```

## 持续集成（CI）

`.github/workflows/ci.yml` 在 push 到 `main` 及 Pull Request 时运行两个任务：

- **Backend Test**：启动 MySQL 8 service，把 `application.yml.example` 复制为 `application.yml`，用环境变量注入测试用 `DB_PASSWORD`、`JWT_SECRET`，执行 `schema.sql` 与 `data.sql` 后运行 `mvn -B test`；
- **Frontend Build**：Node 20 下执行 `npm ci` 与 `npm run build`。

CI 中的数据库口令与 JWT 密钥均为一次性测试值，不包含任何真实密钥。

## 测试账号

| 用户名 | 密码 | 角色 | 说明 |
|--------|------|------|------|
| `admin` | 123456 | 超级管理员 | 可管理所有非超级管理员用户（不能操作其他超级管理员）；可审批活动、经费申请和部长换届；对活动只能查看、取消、删除和审批，不能新增/编辑活动，也不能审核活动报名 |
| `2021001` | 123456 | 社长 + 成员 | 计算机协会社长 |
| `2021002` | 123456 | 副社长 | 计算机协会副社长 |
| `2022001` | 123456 | 部长 + 社长 | 计算机协会技术部部长 / 篮球社社长 |
| `2022002` | 123456 | 成员 + 社长 | 计算机协会成员 / 文学社社长 |
| `2023001` | 123456 | 学生 + 成员 + 社长 | 普通学生 / 计算机协会、篮球社、文学社成员 / 志愿者协会社长 |

## 主要功能

- **用户与权限**：全局角色（超级管理员 / 管理员 / 社长 / 副社长 / 部长 / 副部长 / 成员 / 学生）与社团职位两级权限控制；密码 BCrypt 加盐存储，JWT 鉴权并支持 Token 主动失效；用户列表展示在线/离线状态；个人中心支持修改资料、更换头像与修改密码。
- **入社申请**：学生可提交入社申请（填写理由）、查看本人申请记录；社团管理者或系统管理员审批；通过后自动成为社团成员并同步角色与社团统计；被拒绝后可重新申请。
- **社团与部门**：社团增删改查与 Logo、类别维护；部门增删改查；社团详情展示社长、成员数等信息。
- **社团成员**：成员列表、按学号查找添加、职位调整、移除成员；职位变更自动同步全局角色、社团成员数与社长信息。
- **活动管理**：部长创建活动需超级管理员审批；活动状态按开始/结束时间每分钟自动流转（未开始 / 进行中 / 已结束）；支持报名截止时间、最大人数、封面图、取消活动（记录取消原因）。
- **活动报名**：公开报名、部长审核通过/拒绝、满员控制；未开始时学生可取消报名，报名被拒绝或已取消后可重新报名。
- **经费申请**：部长针对已审批活动申请经费，超级管理员审批通过/拒绝，支持按状态筛选与「我的申请」分页。
- **部长换届**：部长推荐接任人选，超级管理员审批通过后自动交接职位与角色。
- **公告**：全校公告限管理员发布，社团公告限本社团管理职位发布，支持置顶与首页最新公告展示。
- **动态社区**：发布校园/社团动态（最多 9 张图片）、编辑与删除；点赞/取消点赞；评论与删除评论（评论作者、动态作者、管理员可删）。
- **图片上传**：统一上传接口，本地目录存储，校验格式与大小，返回可直接访问的图片地址。
- **首页统计**：统计卡片（社团、活动、公告、用户/我的报名）与 ECharts 图表（社团类别分布、活动状态分布、近 6 个月活动趋势、经费审批 / 我的报名状态）。

### 用户管理范围说明

| 角色 | 可管理的用户 |
|------|--------------|
| 超级管理员 | 所有非超级管理员账号（管理员、社长、副社长、部长、副部长、普通学生等）均可编辑、禁用、删除；**仍不能操作其他超级管理员** |
| 管理员 | 所有低于管理员的用户；不能管理同级管理员与超级管理员 |
| 社长/副社长 | 仅本社团内职位等级低于自己的用户 |
| 部长/副部长 | 仅本社团内职位等级低于自己的用户 |

> 超级管理员对活动的权限仍以现有规则为准：可查看、取消、删除活动并审批部长提交的活动，但不能新增或编辑活动信息。

## 项目结构

```
campus-club-management/   # Spring Boot 后端
  src/main/java/org/example/campusclubmanagement/
    controller/   # 接口层
    service/      # 业务层（含 PermissionChecker 通用权限组件）
    mapper/       # 数据访问层
    entity/ dto/  # 实体与传输对象
    config/       # 配置（JWT 拦截、MyBatis Plus、WebMvc）
  src/main/resources/db/   # schema.sql / data.sql
frontend/                # Vue 3 前端
  src/api/       # 接口封装
  src/views/     # 页面
  src/router/    # 路由与权限
```

## 更多文档

- [系统架构说明](docs/architecture.md)：架构图、模块划分、两级权限模型与核心流程
- [数据库 ER 图](docs/er-diagram.md)：15 张表关系与字段说明
- [测试报告](docs/test-report.md)：测试环境、58 个测试覆盖与手动验证清单
- [演示指南](docs/demo-guide.md)：演示账号与答辩演示推荐顺序
