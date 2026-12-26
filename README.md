# 大学生社团管理系统

基于 Spring Boot 3 + Vue 3 + MySQL 的大学生社团管理系统，覆盖社团、成员、活动、活动审批、活动报名、经费申请审批、部长换届、公告与校园动态等业务流程。

## 技术栈

| 层 | 技术 |
|----|------|
| 后端 | Spring Boot 3.3、MyBatis Plus、MySQL 8、JWT、BCrypt、SpringDoc OpenAPI |
| 前端 | Vue 3、Vite、Element Plus、Pinia、Vue Router |
| 构建 | Maven、npm |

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
| `admin` | 123456 | 超级管理员 | 拥有所有权限 |
| `2021001` | 123456 | 社长 + 成员 | 计算机协会社长 |
| `2021002` | 123456 | 副社长 | 计算机协会副社长 |
| `2022001` | 123456 | 部长 + 社长 | 计算机协会技术部部长 / 篮球社社长 |
| `2022002` | 123456 | 成员 + 社长 | 计算机协会成员 / 文学社社长 |
| `2023001` | 123456 | 学生 + 成员 + 社长 | 普通学生 / 计算机协会、篮球社、文学社成员 / 志愿者协会社长 |

## 主要功能

- **用户与权限**：基于角色（超级管理员 / 管理员 / 社长 / 副社长 / 部长 / 成员）与社团职位的两级权限控制，密码 BCrypt 加盐存储，JWT 鉴权。
- **社团管理**：社团与部门的增删改查；超级管理员可管理全部社团，社长/副社长可管理本社团部门。
- **活动管理**：部长发起活动需超级管理员审批；审批通过后公开展示并接受报名；负责人审批报名、控制人数。
- **经费申请**：部长向学校申请活动经费，超级管理员审批通过/拒绝，部长可查看审批结果。
- **部长换届**：部长推荐接任人选，超级管理员审批通过后自动交接职位与角色。
- **公告与动态**：全校公告限管理员发布，社团公告限本社团管理者；校园动态广场支持发布与浏览。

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
