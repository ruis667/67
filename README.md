# 外卖点单系统

> 课程期末项目 · 前后端分离 · RBAC 权限管理

- 仓库：<https://github.com/ruis667/67>
- 技术栈：Java 17 + Spring Boot 3.5.8 + Spring Security 6.5.7 + JWT + Spring JDBC + MySQL + Vue 3 + Element Plus

## 一、项目简介

电话、微信订外卖容易出现漏单、记错地址、无法查进度等问题。本系统把「看菜单 → 加购物车 → 下单 → 商家接单 → 商家自配送或外卖员配送 → 确认送达 / 驳回 / 取消」搬到线上，并把认证、RBAC、数据归属校验、订单状态机、分页搜索、统一异常处理等后端能力作为实现重点。

本项目的目标用户：

- **顾客**：浏览菜单、搜索菜品、填写配送地址下单、查看订单进度、取消待接单订单、与商家/外卖员留言；
- **商家**：查看全部订单、接单、确认送达、驳回订单、管理菜品与库存；
- **外卖员**：查看可接配送单、抢单、确认送达；
- **管理员**：管理用户、角色与权限、菜品、公告，并可以执行商家侧的订单管理操作。

### 1.1 系统角色

| 角色 | 编码 | 说明 |
| --- | --- | --- |
| 顾客 | `CUSTOMER` | 注册后的默认角色；下单、查看/取消自己的订单 |
| 商家 | `MERCHANT` | 查看全部订单、接单、送达、驳回；查看菜单和公告 |
| 外卖员 | `RIDER` | 查看待配送订单、接配送单、确认送达；注册时可选择，也可由管理员分配 |
| 管理员 | `ADMIN` | 默认拥有全部权限；管理用户、角色、权限、菜品、公告和订单 |

系统支持一个用户拥有多个角色；用户的权限取所有角色权限的并集。

### 1.2 演示账号

应用启动时由 `DemoDataSeeder` 自动创建以下账号，密码均为 `abc123`，数据库中保存的是 BCrypt 哈希而不是明文：

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| `customer` | `abc123` | CUSTOMER |
| `merchant` | `abc123` | MERCHANT |
| `rider` | `abc123` | RIDER |
| `admin` | `abc123` | ADMIN |

## 二、团队与分工

| 项目 | 内容 |
| --- | --- |
| 组名 | 第 67 组 |
| 组别 | 2 人组 |
| 题目 | 外卖点单系统 |
| 仓库 | [ruis667/67](https://github.com/ruis667/67) |

| 姓名 | 学号 | 负责模块 | 主要文件/目录 | 贡献比例 |
| --- | --- | --- | --- | ---: |
| 袁靖卿（@ruis667） | 24219111239 | 项目架构；认证与安全；RBAC；菜品、订单、公告的基础业务；分页搜索、统一响应与异常处理；测试与部署文档 | `backend/src/main/java/org/example/{config,controller,service,dao,security,util}/`<br>`backend/src/test/java/org/example/`<br>`frontend/src/App.vue`、`frontend/src/api/`<br>`docker-compose.yml`、`start.bat`、`stop.bat`、`README.md` | 70% |
| 宋永凯（@2646337486-cmd） | 24219111236 | 菜品库存与售罄；下单配送地址；订单留言与未读提醒；外卖员角色和配送流程；前端界面改版；订单删除与响应 VO 重构；MySQL 5.7 兼容、安全加固与环境变量配置修复 | `backend/src/main/java/org/example/service/{DishService,OrderService,OrderMessageService}.java`<br>`backend/src/main/java/org/example/controller/OrderMessageController.java`<br>`backend/src/main/java/org/example/dao/OrderMessageDaoImpl.java`<br>`backend/src/main/java/org/example/vo/`<br>`frontend/src/components/`、`frontend/src/store/unread.js`<br>`backend/src/test/java/org/example/{StockTest,DeliveryAddressTest,OrderMessageTest,RiderTest,SecretsConfigTest,AdminOrderDeleteTest,ResponseVoTest,SecurityHardeningTest}.java`<br>`docs/sql/` | 30% |
| **合计** | — | — | — | **100%** |

> 两人均提交了后端业务代码和单元测试代码；贡献比例由两位成员共同确认。Git 提交记录和 GitHub 贡献者页面均可核对。

### Git 协作方式

- `main` 为主分支，功能在 `feature/*`、修复在 `fix/*` 分支开发；
- 合并使用 Pull Request，合并前由另一位成员在 GitHub 上 review 并点击 **Approve**；
- PR `#7` 到 `#14` 的安全加固、MySQL 5.7 兼容、订单 CRUD、响应 VO 重构和文档更新均已由另一位成员 review 后合并；后续改动继续执行同一流程；
- 分支、提交信息和敏感信息约定见 [docs/CONTRIBUTING.md](docs/CONTRIBUTING.md)。

## 三、技术栈

| 层 | 技术及版本 |
| --- | --- |
| 运行时 | JDK 17（本机验证 17.0.12） |
| 后端 | Spring Boot 3.5.8、Spring Security 6.5.7、Spring Web、Spring Validation、Spring JDBC（JdbcTemplate） |
| 认证 | JWT（jjwt 0.12.3，HMAC 签名）+ BCrypt 密码哈希 + 注销黑名单 |
| 数据库 | MySQL 5.7.44（utf8mb4）+ mysql-connector-j 9.5.0 |
| 接口文档 | springdoc-openapi 2.8.5（Swagger UI） |
| 前端 | Vue 3.5.25、Element Plus 2.12.0、Axios 1.13.2、Vite 5.4.21 |
| 测试 | JUnit 5 + MockMvc + JaCoCo 0.8.12（104 个用例） |
| 构建/部署 | Maven Wrapper 3.9.9；Docker Compose（可选） |
| 缓存 | 未使用 Redis（可选技术） |

> SQL 使用 MySQL 5.7 和 8.0 都支持的写法；当前完整测试与演示环境为 MySQL 5.7.44。

## 四、系统架构

### 4.1 总体架构图

```mermaid
flowchart LR
    browser["浏览器"] --> frontend["Vue 3 + Element Plus 前端<br/>Axios 统一添加 Bearer Token"]
    subgraph backend["Spring Boot 3 后端"]
        filter["Spring Security<br/>JwtAuthenticationFilter"]
        filter --> c["Controller 接口层<br/>@PreAuthorize"]
        c --> s["Service 业务层<br/>业务规则 / 归属校验 / 状态机"]
        s --> d["DAO 数据访问层<br/>JdbcTemplate"]
        c -.-> doc["springdoc / Swagger UI"]
    end
    frontend -->|"HTTP / JSON<br/>/restCase2"| filter
    d --> db[("MySQL<br/>11 张表")]
```

本项目未使用 Redis、消息队列或第三方外部服务；系统只包含浏览器、Vue 前端、Spring Boot 后端和 MySQL。

### 4.2 后端分层

| 层 | 包 | 主要职责 |
| --- | --- | --- |
| 接入和安全 | `config` | `SecurityFilterChain`、JWT 过滤器、`UserDetailsService`、启动前密钥检查、演示账号初始化 |
| 控制层 | `controller` | 路由、参数接收、`@PreAuthorize` 权限声明、接口返回 |
| 业务层 | `service` | 参数校验、RBAC 权限来源、业务规则、订单状态机、数据归属校验、事务 |
| 数据层 | `dao` | JdbcTemplate 参数化 SQL、分页查询、行映射 |
| 领域 / DTO / VO | `domain`、`dto`、`vo` | 数据库实体、请求 DTO、分页结果、统一返回结构，以及用户、菜品、订单、角色等响应 VO |
| 安全 / 横切 | `security`、`util`、`exception` | 当前用户、Token 黑名单、登录失败计数、JWT 工具、统一异常处理 |

业务接口通过 `vo` 包返回 `UserVO`、`DishVO`、`OrderVO`、`RoleVO` 等响应对象，不直接把数据库实体返回给前端。

### 4.3 从登录到接口权限校验

```mermaid
sequenceDiagram
    autonumber
    actor U as 用户
    participant FE as Vue 前端
    participant C as AuthController
    participant AM as AuthenticationManager
    participant UDS as CustomUserDetailsService
    participant DB as MySQL
    participant F as JwtAuthenticationFilter
    participant SC as SecurityFilterChain
    participant BIZ as 业务 Controller / Service

    U->>FE: 输入用户名和密码
    FE->>C: POST /auth/login
    C->>AM: 认证请求
    AM->>UDS: loadUserByUsername
    UDS->>DB: 查询用户、角色和权限
    DB-->>UDS: 用户记录和权限集合
    UDS-->>AM: 用户信息和 authorities
    AM->>AM: BCrypt 校验密码
    AM-->>C: 认证成功 / 认证失败
    C-->>FE: JWT + roles + permissions
    FE->>FE: 保存 token（localStorage）

    U->>FE: 点击业务页面
    FE->>F: 携带 Authorization: Bearer token
    F->>F: 验签、检查过期时间、检查 jti 黑名单
    F->>UDS: 每次请求重新加载最新角色和权限
    UDS->>DB: 查询 user_roles / role_permissions
    DB-->>UDS: 最新 authorities
    UDS-->>F: 用户信息
    F->>F: 构造 Authentication 并写入 SecurityContext
    F->>SC: 继续过滤链
    SC->>BIZ: 已认证请求
    BIZ->>BIZ: @PreAuthorize 校验接口权限
    BIZ->>BIZ: Service 校验数据归属和状态
    BIZ->>DB: 执行查询 / 更新
    DB-->>BIZ: 业务数据
    BIZ-->>FE: 统一 JSON 响应
```

注册时用户名唯一，密码长度 6~20 且必须同时包含字母和数字，均由后端校验；密码使用 BCrypt 哈希保存，`User.password` 只允许反序列化、不会序列化输出，任何接口都不会返回密码字段。

登录失败统一返回「用户名或密码错误」；同一用户名连续失败 5 次后锁定 10 分钟（返回 429）。JWT 有效期为 24 小时；退出登录时把当前 token 的 `jti` 加入服务端黑名单，之后用旧 token 访问受保护接口会返回 401。

## 五、RBAC 设计

### 5.1 角色列表

| 角色 | 编码 | 说明 |
| --- | --- | --- |
| 顾客 | `CUSTOMER` | 新用户默认角色；下单，查看/取消自己的订单 |
| 商家 | `MERCHANT` | 查看全部订单，接单、驳回、确认送达 |
| 外卖员 | `RIDER` | 查看待配送订单，接配送单，确认送达；注册时可选，也可由管理员分配 |
| 管理员 | `ADMIN` | 默认拥有全部权限，管理用户、角色、权限、菜品、公告等 |

### 5.2 角色 × 权限矩阵

| 权限 | 说明 | CUSTOMER | MERCHANT | RIDER | ADMIN |
| --- | --- | :---: | :---: | :---: | :---: |
| `dish:read` | 查看菜单/菜品 | ✅ | ✅ | ❌ | ✅ |
| `dish:create` | 新增菜品 | ❌ | ❌ | ❌ | ✅ |
| `dish:update` | 修改/上下架/设置库存 | ❌ | ❌ | ❌ | ✅ |
| `dish:delete` | 删除菜品 | ❌ | ❌ | ❌ | ✅ |
| `order:create` | 下单 | ✅ | ❌ | ❌ | ✅ |
| `order:read:self` | 查看自己的订单 | ✅ | ❌ | ❌ | ✅ |
| `order:read:all` | 查看全部订单 | ❌ | ✅ | ❌ | ✅ |
| `order:accept` | 商家接单 | ❌ | ✅ | ❌ | ✅ |
| `order:complete` | 商家确认送达 | ❌ | ✅ | ❌ | ✅ |
| `order:reject` | 商家驳回订单 | ❌ | ✅ | ❌ | ✅ |
| `order:cancel` | 取消自己的待接单订单 | ✅ | ❌ | ❌ | ✅ |
| `order:read:deliver` | 查看待配送订单 | ❌ | ❌ | ✅ | ✅ |
| `order:grab` | 外卖员接配送单 | ❌ | ❌ | ✅ | ✅ |
| `order:deliver` | 外卖员确认送达 | ❌ | ❌ | ✅ | ✅ |
| `order:delete` | 删除已结束的订单 | ❌ | ❌ | ❌ | ✅ |
| `message:read` | 查看订单留言 | ✅ | ✅ | ✅ | ✅ |
| `message:send` | 发送订单留言 | ✅ | ✅ | ✅ | ✅ |
| `announcement:read` | 查看公告 | ✅ | ✅ | ✅ | ✅ |
| `announcement:manage` | 发布、修改、删除公告 | ❌ | ❌ | ❌ | ✅ |
| `user:read` | 查看用户列表和详情 | ❌ | ❌ | ❌ | ✅ |
| `user:manage` | 新增、修改、删除、禁用/启用用户 | ❌ | ❌ | ❌ | ✅ |
| `user:role` | 为用户分配角色 | ❌ | ❌ | ❌ | ✅ |
| `role:read` | 查看角色和权限列表 | ❌ | ❌ | ❌ | ✅ |
| `role:manage` | 新增、修改、删除角色及分配权限 | ❌ | ❌ | ❌ | ✅ |

### 5.3 权限如何落地

1. **数据模型**：`users`、`roles`、`permissions`、`user_roles`、`role_permissions` 五张表，当前种子数据含 24 个权限码。一个用户可拥有多个角色；权限数据不写在常量类中。
2. **接口级校验**：菜品、订单操作、留言、用户、角色、公告等 Controller 方法使用 `@PreAuthorize("…")`；订单详情先校验 `order:read:self` / `order:read:all` / `order:read:deliver` 之一，再由 Service 根据本人、接单外卖员或商家/管理员身份做归属校验；无权限返回 403。
3. **数据级校验**：顾客只能查看/取消自己的订单；外卖员只能查看自己接的配送单；订单留言只对订单当事人、商家和管理员开放。请求中修改订单 ID 不能越权访问别人的数据，越权返回 403。
4. **权限实时生效**：JWT 中只保存用户名、`jti` 和用于展示的角色；`JwtAuthenticationFilter` 每次请求都通过 `CustomUserDetailsService` 从数据库重新读取最新的角色和权限，因此管理员修改角色或权限后，用户下一次请求即按新权限执行。
5. **当前用户权限**：登录后可通过 `GET /auth/current` 获取当前用户的角色和权限列表。

## 六、数据库设计

### 6.1 ER 图

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : "拥有"
    ROLES ||--o{ USER_ROLES : "被分配"
    ROLES ||--o{ ROLE_PERMISSIONS : "拥有"
    PERMISSIONS ||--o{ ROLE_PERMISSIONS : "被授予"
    USERS ||--o{ ORDERS : "下单"
    USERS ||--o{ ORDERS : "配送"
    ORDERS ||--|{ ORDER_ITEMS : "包含"
    DISHES ||--o{ ORDER_ITEMS : "被点"
    ORDERS ||--o{ ORDER_MESSAGES : "留言"
    USERS ||--o{ ORDER_MESSAGES : "发送"
    ORDERS ||--o{ ORDER_MESSAGE_READS : "已读位置"
    USERS ||--o{ ORDER_MESSAGE_READS : "阅读"
    USERS ||--o{ ANNOUNCEMENTS : "发布"

    USERS {
        int id PK
        varchar username UK
        varchar password "BCrypt 密文"
        varchar nickname
        boolean enabled
        timestamp created_at
        timestamp updated_at
    }
    ROLES {
        int id PK
        varchar code UK
        varchar name
        varchar description
        timestamp created_at
    }
    PERMISSIONS {
        int id PK
        varchar code UK
        varchar name
        timestamp created_at
    }
    USER_ROLES {
        int user_id PK
        int role_id PK
    }
    ROLE_PERMISSIONS {
        int role_id PK
        int permission_id PK
    }
    DISHES {
        int id PK
        varchar name UK
        varchar category
        decimal price
        varchar description
        varchar status "ON_SALE / OFF_SALE"
        int stock "剩余份数，-1 为不限量"
        timestamp created_at
        timestamp updated_at
    }
    ORDERS {
        int id PK
        varchar order_no UK
        int user_id FK
        varchar status "PENDING / ACCEPTED / COMPLETED / REJECTED / CANCELLED"
        decimal total_amount
        varchar remark
        varchar address
        varchar reject_reason
        int rider_id FK "接单外卖员，可为空"
        timestamp created_at
        timestamp updated_at
    }
    ORDER_ITEMS {
        int id PK
        int order_id FK
        int dish_id
        varchar dish_name "下单时快照"
        decimal price "下单时快照"
        int quantity
    }
    ORDER_MESSAGES {
        int id PK
        int order_id FK
        int sender_id
        varchar sender_name "昵称快照"
        varchar sender_role "CUSTOMER / MERCHANT / RIDER / ADMIN / SYSTEM"
        varchar content "最多 500 字"
        timestamp created_at
    }
    ORDER_MESSAGE_READS {
        int order_id PK
        int user_id PK
        int last_read_id "该用户在该订单最后读到的留言 ID"
    }
    ANNOUNCEMENTS {
        int id PK
        varchar title
        varchar content
        int publisher_id FK
        varchar status "PUBLISHED / HIDDEN"
        timestamp created_at
        timestamp updated_at
    }
```

### 6.2 表用途说明

| 表 | 用途 |
| --- | --- |
| `users` | 用户账号、BCrypt 密码、昵称、启用状态、时间戳 |
| `roles` | 角色定义（ADMIN / MERCHANT / CUSTOMER / RIDER） |
| `permissions` | 权限定义（接口/操作级权限码） |
| `user_roles` | 用户与角色的多对多关系，支持一个用户多个角色 |
| `role_permissions` | 角色与权限的多对多关系 |
| `dishes` | 菜品、类别、价格、上下架状态、库存 |
| `orders` | 订单主表：订单号、下单用户、状态、金额、地址、驳回原因、接单外卖员 |
| `order_items` | 订单明细；保存菜名和价格快照，历史订单不随菜品改价变化 |
| `order_messages` | 订单留言/客服沟通，保存发送者和角色快照 |
| `order_message_reads` | 每个用户每笔订单的已读位置，用于计算未读留言数 |
| `announcements` | 公告、发布人、发布/隐藏状态 |

共 11 张表（5 张 RBAC 表 + 6 张业务/关联表），满足至少 8 张表的要求。`users.username`、`roles.code`、`permissions.code`、`dishes.name`、`orders.order_no` 有唯一约束；`user_roles` 和 `role_permissions` 使用联合主键。种子角色、权限、角色权限关系和菜品位于 [data.sql](backend/src/main/resources/data.sql)，演示账号由启动时的 `DemoDataSeeder` 创建。建表脚本见 [schema.sql](backend/src/main/resources/schema.sql)。

## 七、核心业务流程与功能清单

### 7.1 订单状态机

```mermaid
stateDiagram-v2
    [*] --> PENDING: 顾客下单
    PENDING --> ACCEPTED: 商家接单
    PENDING --> REJECTED: 商家驳回（必须填写原因）
    PENDING --> CANCELLED: 顾客取消待接单订单
    ACCEPTED --> COMPLETED: 商家 / 已接单的外卖员确认送达
    COMPLETED --> [*]
    REJECTED --> [*]
    CANCELLED --> [*]
```

关键规则：

- 下单价格和总金额由后端按数据库中的菜品价格计算，不接受前端传入的金额；
- 下单必须填写配送地址；菜品必须存在、在售且库存足够；
- 下单请求和菜品请求使用 `@Valid` + Bean Validation，其余业务规则在 Service 层校验，非法输入返回 400；
- 下单扣库存，取消和驳回时回补库存；用带条件的 `UPDATE` 防止并发超卖；
- 状态更新语句带 `WHERE status = ?` 条件；非法状态跳转返回 409；
- 外卖员抢单使用 `WHERE status = 'ACCEPTED' AND rider_id IS NULL` 的条件更新，两个外卖员同时抢同一单时只有一个成功；
- 订单留言只有订单当事人、商家和管理员可读可写，留言打开后更新已读位置，未读数由后端计算。

### 7.2 功能清单（按角色）

| 角色 | 已实现功能 |
| --- | --- |
| 游客 | 注册（默认 CUSTOMER，注册时可选择 RIDER）、登录、查看健康检查 |
| 顾客 CUSTOMER | 看菜单（分页、关键词/分类筛选、只看在售）、查看库存、填写配送地址下单、我的订单（状态筛选、搜索、分页）、取消自己的待接单订单、查看公告、在订单详情中查看接单外卖员、订单留言与未读提醒 |
| 商家 MERCHANT | 全部订单（状态/关键字筛选、分页）、接单、确认送达、驳回并填写原因、查看菜品、查看公告、订单留言与未读提醒 |
| 外卖员 RIDER | 配送工作台（可接订单 / 我的配送，每 5 秒刷新）、接配送单、确认送达、订单留言与未读提醒、查看公告 |
| 管理员 ADMIN | 顾客/商家/外卖员/管理员全部接口权限；菜品增删改、上下架与库存；删除已结束订单；用户增删改查、禁用/启用、分配多角色；角色增删改查与分配权限；公告发布、修改、隐藏、删除；Swagger 接口文档 |
| 所有登录用户 | 退出登录（旧 token 服务端失效）、当前用户与权限、健康检查、查看 Swagger |

> 管理员端的前端页面还附带一个本地小游戏，成绩只保存在浏览器 `localStorage`，不属于后端业务数据。

## 八、接口文档

启动后端后可以访问：

- Swagger UI：<http://localhost:8080/restCase2/swagger-ui/index.html>
- OpenAPI JSON：<http://localhost:8080/restCase2/v3/api-docs>

除注册、登录和健康检查外，接口需要请求头 `Authorization: Bearer <token>`。

成功响应由 `ApiResponseAdvice` 统一包装为：

```json
{ "code": 0, "message": "OK", "data": {}, "success": true }
```

业务异常、参数校验错误、请求体格式错误、权限不足、不存在的路径、不支持的方法以及未预期异常，都会转为带 HTTP 状态码的统一 JSON；认证失败返回 401、权限不足返回 403、参数错误返回 400、状态冲突返回 409、未预期异常返回 500。响应不包含 Java 堆栈或内部异常信息；登录接口失败统一提示「用户名或密码错误」，避免泄露用户是否存在。

### 8.1 接口列表

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/auth/register` | 公开 | 注册（默认 CUSTOMER；可传 `registerAs: "RIDER"`；ADMIN/MERCHANT 只能由管理员分配） |
| POST | `/auth/login` | 公开 | 登录，返回 token、角色和权限 |
| POST | `/auth/logout` | 登录 | 注销当前 token（加入服务端黑名单，之后返回 401） |
| GET | `/auth/current` | 登录 | 当前用户、角色、权限列表 |
| GET | `/health` | 公开 | 健康检查 |
| GET | `/dishes?keyword=&category=&onSaleOnly=&page=&size=` | `dish:read` | 菜品分页、搜索、筛选 |
| GET | `/dishes/{id}` | `dish:read` | 菜品详情 |
| POST | `/dishes` | `dish:create` | 新增菜品 |
| PUT | `/dishes/{id}` | `dish:update` | 修改/上下架/设置库存（不传库存时保持原值） |
| DELETE | `/dishes/{id}` | `dish:delete` | 删除菜品 |
| POST | `/orders` | `order:create` | 下单；金额由后端计算，库存不足返回 409 |
| GET | `/orders/my?status=&keyword=&page=&size=` | `order:read:self` | 我的订单（分页、搜索、状态筛选） |
| GET | `/orders?status=&keyword=&page=&size=` | `order:read:all` | 全部订单（商家/管理员） |
| GET | `/orders/{id}` | `order:read:self` / `order:read:all` / `order:read:deliver` + 归属校验 | 订单详情：本人、接单外卖员或拥有 `order:read:all` 的人员可看 |
| POST | `/orders/{id}/accept` | `order:accept` | 商家接单 |
| POST | `/orders/{id}/complete` | `order:complete` | 商家确认送达 |
| POST | `/orders/{id}/reject` | `order:reject` | 驳回，body `{"reason":"…"}` |
| POST | `/orders/{id}/cancel` | `order:cancel` | 取消自己的待接单订单 |
| GET | `/orders/deliverable` | `order:read:deliver` | 外卖员工作台：可接配送单和我的配送单 |
| POST | `/orders/{id}/grab` | `order:grab` | 外卖员接配送单 |
| POST | `/orders/{id}/deliver` | `order:deliver` | 外卖员确认送达 |
| DELETE | `/orders/{id}` | `order:delete` | 管理员删除已结束订单（COMPLETED / REJECTED / CANCELLED）；进行中返回 409 |
| GET | `/orders/{id}/messages` | `message:read` | 订单留言；打开即推进已读位置 |
| POST | `/orders/{id}/messages` | `message:send` | 发送留言（1~500 字） |
| GET | `/orders/messages/unread` | `message:read` | 未读留言数 |
| GET | `/users?keyword=&role=&enabled=&page=&size=` | `user:read` | 用户分页、搜索、筛选 |
| GET | `/users/{id}` | `user:read` | 用户详情 |
| GET | `/users/roles` | `role:read` | 角色 × 权限矩阵（含角色列表） |
| POST | `/users` | `user:manage` | 新增用户（可指定角色） |
| PUT | `/users/{id}` | `user:manage` | 修改昵称 / 启用状态 |
| DELETE | `/users/{id}` | `user:manage` | 删除用户（不能删除自己） |
| PUT | `/users/{id}/enabled` | `user:manage` | 禁用 / 启用用户 |
| PUT | `/users/{id}/roles` | `user:role` | 分配角色（覆盖式，支持多角色） |
| GET | `/roles` | `role:read` | 角色列表（含各自权限） |
| GET | `/roles/permissions` | `role:read` | 权限列表 |
| GET | `/roles/{id}` | `role:read` | 角色详情 |
| POST | `/roles` | `role:manage` | 新增角色 |
| PUT | `/roles/{id}` | `role:manage` | 修改角色 |
| PUT | `/roles/{id}/permissions` | `role:manage` | 给角色分配权限 |
| DELETE | `/roles/{id}` | `role:manage` | 删除角色（仍有用户使用则返回 409） |
| GET | `/announcements?keyword=&page=&size=` | `announcement:read` | 公告分页（普通用户只看已发布） |
| GET | `/announcements/{id}` | `announcement:read` | 公告详情 |
| POST | `/announcements` | `announcement:manage` | 发布公告 |
| PUT | `/announcements/{id}` | `announcement:manage` | 修改 / 隐藏公告 |
| DELETE | `/announcements/{id}` | `announcement:manage` | 删除公告 |

## 九、本地运行步骤

### 9.1 环境要求

| 软件 | 版本/说明 |
| --- | --- |
| JDK | 17 或更高（本项目使用 17） |
| MySQL | 5.7 或 8.0；需要可用的 MySQL 账号 |
| Node.js / npm | 建议 Node 18+（Vite 5 需要） |
| Git | 克隆仓库使用 |
| Docker Desktop | 可选，只有使用 Docker Compose 时需要 |

### 9.2 建库并导入数据

```bash
# 在仓库根目录执行
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS springtest DEFAULT CHARACTER SET utf8mb4;"
mysql -uroot -p --default-character-set=utf8mb4 springtest < backend/src/main/resources/schema.sql
mysql -uroot -p --default-character-set=utf8mb4 springtest < backend/src/main/resources/data.sql
```

`schema.sql` 会重建全部表；`data.sql` 使用 `INSERT IGNORE`，可以重复执行。数据库只需要提前存在，表和数据由上面两个脚本创建。

> 如果演示库是旧版本留下的且没有重建，请补充执行 `docs/sql/upgrade-order-delete.sql`，为新功能增加 `order:delete` 权限；全新按上面步骤建库不需要执行。

### 9.3 配置本机密码和 JWT 密钥（必做）

仓库里不保存任何真实的数据库密码或 JWT 密钥。可以任选一种方式：

**方式 A：在仓库根目录新建 `application-local.yml`**（已被 `.gitignore` 忽略，不会提交）：

```yaml
# 本机私有配置，不要提交到仓库
DB_PASSWORD: "你的 MySQL 密码"
JWT_SECRET: "至少 32 个字符的随机字符串"
```

可用 `openssl rand -base64 48` 生成 JWT 密钥。

**方式 B：直接设置环境变量**：

```bat
:: Windows CMD
set DB_PASSWORD=你的MySQL密码
set JWT_SECRET=至少32个字符的随机字符串
```

```bash
# Git Bash / Linux / macOS
export DB_PASSWORD='你的MySQL密码'
export JWT_SECRET='至少32个字符的随机字符串'
```

缺少 `DB_PASSWORD` 或 `JWT_SECRET`、或者 `JWT_SECRET` 少于 32 字节时，后端启动前会给出提示并退出。`DB_URL`、`DB_USERNAME` 等可选变量见 [.env.example](.env.example)。

### 9.4 启动后端

```bash
cd backend
# Windows
mvnw.cmd spring-boot:run
# Git Bash / Linux / macOS
./mvnw spring-boot:run
```

默认端口 `8080`，所有接口前缀为 `/restCase2`。启动后访问 <http://localhost:8080/restCase2/health> 应返回 `UP`。

### 9.5 启动前端

```bash
cd frontend
npm install          # 首次运行需要
npm run dev
```

前端默认地址为 <http://localhost:3000>，Vite 会把 `/restCase2` 代理到 `http://localhost:8080`。生产构建使用 `npm run build`。

### 9.6 一键启动和停止（可选）

完成 9.2 的建库、9.3 的密钥配置，并至少执行过一次 `cd frontend && npm install` 之后，可以直接双击仓库根目录的 `start.bat`。脚本会自动选择可用端口、启动后端和前端并打开浏览器；`stop.bat` 用于停止本次启动的进程。

### 9.7 Docker Compose（可选）

安装了 Docker Desktop 时，可以不用本机 MySQL：

```bash
cp .env.example .env        # Windows 使用 copy .env.example .env
# 在 .env 中填写 DB_PASSWORD 和 JWT_SECRET
docker compose up -d --build
```

- 前端：<http://localhost:3000>
- 后端：<http://localhost:8080/restCase2>
- MySQL 映射到宿主机 `3307`；容器首次启动时自动执行 `schema.sql` 和 `data.sql`
- `.env` 已被 `.gitignore` 忽略；不要把真实密码提交到仓库

## 十、测试说明

### 10.1 测试库

测试使用独立的 `springtest_test` 数据库，不会污染演示库 `springtest`。首次运行测试前执行：

```bash
mysql -uroot -p < docs/sql/create-test-db.sql
```

该库不需要提前建表，每次运行测试都会自动重建表并灌入种子数据。测试数据库使用和正式环境相同的 `DB_PASSWORD` 环境变量或 `application-local.yml` 配置。

如果 MySQL 不在 `localhost:3306`，可以用 `TEST_DB_URL` 指向测试库，例如：

```bash
TEST_DB_URL="jdbc:mysql://localhost:3307/springtest_test?characterEncoding=utf8&allowPublicKeyRetrieval=true&useSSL=false" mvn test
```

### 10.2 运行测试

```bash
cd backend
# Windows
mvnw.cmd test
# Git Bash / Linux / macOS
./mvnw test
```

测试命令运行全部后端用例，并生成 JaCoCo 报告：`backend/target/site/jacoco/index.html`。

本次验证环境为 MySQL 5.7.44、JDK 17.0.12，结果如下：

- **104 个用例，0 失败，0 错误，0 跳过**；
- 104 个测试方法中，103 个业务/接口用例基于 JUnit 5 + MockMvc 且包含断言；另有 1 个 Spring 上下文加载测试（`DemoApplicationTests`）。没有被 `@Disabled` 的测试；
- 接口层 Controller 测试覆盖认证、RBAC、数据归属、订单流转、库存、留言、外卖员、公告、分页搜索、用户/角色管理等接口，数量远超任务书要求的 3 个；
- 实际测试类：`AuthTest`、`RbacTest`、`OwnershipTest`、`RoleChangeTest`、`OrderFlowTest`、`StockTest`、`DeliveryAddressTest`、`OrderMessageTest`、`RiderTest`、`AnnouncementTest`、`PaginationSearchTest`、`HealthAndLockoutTest`、`SecretsConfigTest`、`AdminOrderDeleteTest`、`ResponseVoTest`、`SecurityHardeningTest`、`DemoApplicationTests`。

### 10.3 测试用例清单

| 测试类 | 用例数 | 覆盖内容 |
| --- | ---: | --- |
| `AuthTest` | 7 | 注册、重复用户名、弱密码、登录成功/失败、伪造 token、退出后旧 token 401 |
| `RbacTest` | 8 | 顾客/商家/管理员的 403 与 200 权限校验 |
| `OwnershipTest` | 6 | 顾客看/取消他人订单、列表不混入他人订单、分页归属 |
| `RoleChangeTest` | 6 | 修改角色后旧 token 即时生效、多角色、越权改角色 |
| `OrderFlowTest` | 11 | 服务端算价、接单/送达/驳回/取消、非法跳转 409、非法输入 400 |
| `StockTest` | 8 | 库存扣减、售罄、并发/不足、取消回补和库存设置 |
| `DeliveryAddressTest` | 4 | 下单地址必填、地址校验与商家按地址搜索 |
| `OrderMessageTest` | 8 | 留言、已读、未读数、越权访问、MySQL 5.7 兼容的已读写入 |
| `RiderTest` | 10 | 注册外卖员、配送工作台、抢单、送达、重复抢单和留言 |
| `AnnouncementTest` | 6 | 公告 CRUD、角色拦截、隐藏公告可见性 |
| `PaginationSearchTest` | 6 | 分页、关键字搜索、状态/角色筛选 |
| `HealthAndLockoutTest` | 3 | 健康检查、连续登录失败锁定与成功清零 |
| `SecretsConfigTest` | 3 | 必需密钥缺失、长度校验和配置加载 |
| `AdminOrderDeleteTest` | 6 | 管理员删除已结束订单、非管理员 403、进行中订单 409、级联清理、删除权限归属 |
| `ResponseVoTest` | 6 | 业务接口返回响应 VO、敏感字段不返回、统一响应结构 |
| `SecurityHardeningTest` | 5 | 禁用账号旧 token 401、未预期异常 500 不泄漏、403/404/405 统一格式 |
| `DemoApplicationTests` | 1 | Spring Boot 上下文加载 |
| **合计** | **104** | |

必测场景与测试类对应：

| 必测场景 | 测试类 |
| --- | --- |
| 注册（含重复用户名）、登录成功/失败 | `AuthTest` |
| 退出后旧 Token 失效（401） | `AuthTest` |
| 无权限访问返回 403 | `RbacTest` |
| 数据归属越权拦截 | `OwnershipTest` |
| 订单状态流转与非法跳转 | `OrderFlowTest` |

### 10.4 覆盖率

2026-12-20 在 MySQL 5.7.44 上运行 104 个用例后的 JaCoCo 结果：

- 总行覆盖：**81.8%（1192 / 1457）**
- 分支覆盖：**57.3%（349 / 609）**
- Service 层行覆盖：**73.6%（315 / 428）**，达到任务书要求的 60% 以上

![JaCoCo 覆盖率报告](docs/screenshots/coverage.png)

## 十一、附加分申请

| 项目 | 分值 | 做了什么 | 代码位置 | 如何验证 |
| --- | ---: | --- | --- | --- |
| 公网部署 / Docker Compose 一键启动 | +0.5 | 提供 MySQL、Spring Boot 后端、Nginx + 前端三个容器，一条命令启动完整系统；首次启动自动执行建表和种子数据 | [docker-compose.yml](docker-compose.yml)、[backend/Dockerfile](backend/Dockerfile)、[frontend/Dockerfile](frontend/Dockerfile)、[frontend/nginx.conf](frontend/nginx.conf)、[.env.example](.env.example) | 复制 `.env.example` 为 `.env`，填写 `DB_PASSWORD` 和 `JWT_SECRET`，执行 `docker compose up -d --build`，访问 `http://localhost:3000` 和 `http://localhost:8080/restCase2/health` |

## 十二、第三方代码与开源声明

本项目未使用 RuoYi、JeecgBoot、Pig 等现成的全栈后台脚手架作为项目基础；认证、RBAC 权限校验和业务代码均在本仓库实现。

**关于仓库历史中出现的“图书管理系统 / book-management”字样**：项目建仓时沿用了本组成员此前自行编写的课程练习工程，其中的包名、描述和一个未被调用的接口文件没有及时更正，属于名称填写错误，并非使用了他人的项目或第三方模板。相关名称和遗留文件现已全部更正为本项目的名称。使用的主要开源组件如下：

| 组件 | 用途 |
| --- | --- |
| Spring Boot / Spring Security / Spring JDBC / Spring Validation | 后端框架、认证授权、数据访问和参数校验 |
| jjwt 0.12.3 | JWT 签发、解析和校验 |
| MySQL Connector/J | MySQL JDBC 驱动 |
| springdoc-openapi 2.8.5 | Swagger UI / OpenAPI 接口文档 |
| Vue 3、Element Plus、Axios、Vite | 前端框架、组件库、HTTP 客户端和构建工具 |
| JUnit 5、MockMvc、JaCoCo | 单元测试和覆盖率报告 |
| Maven Wrapper | 构建工具包装，保证团队使用同一 Maven 版本 |

## 十三、AI 使用说明

完整核心 prompt 原文、对应代码文件和人工修改点见 [docs/prompts.md](docs/prompts.md)；其中包含认证/JWT、RBAC 权限校验和订单状态机三类核心 prompt。

- **使用的工具**：DeepSeek / Claude 系列代码助手，用于后端骨架生成、单元测试补全、README 与图表草稿、编译和运行问题排查。
- **一条核心 prompt（原文）**：

  > 这是一个 Spring Boot 3 + Vue 3 的外卖点单系统课程作业。请按「RBAC 角色×权限矩阵、下单→接单→完成/驳回状态机、分页搜索、越权 403、非法状态 409」的要求，补全后端 Service 与 Controller，并给出对应的 MockMvc 测试用例（覆盖认证、403、越权、状态机）。所有校验必须在后端完成，前端校验只算体验。

- **人工做了什么**：确定角色与权限划分、状态机规则和数据库表结构；逐条审查生成代码；补上注销黑名单、订单号唯一性、订单明细价格快照等细节；编写并运行测试、修复失败用例、补充环境变量配置和 MySQL 5.7 兼容性修复。
- **AI 没有做什么**：没有代替成员完成数据库部署，没有绕过权限校验，也没有伪造测试结果或覆盖率数据。

## 十四、已知限制与后续改进

1. Token 黑名单和登录失败锁定计数目前是内存实现，服务重启后会清空；多实例部署时也不共享。
2. 订单留言使用前端每 5 秒轮询刷新，没有使用 WebSocket；页面未打开时不会主动推送。
3. 前端主要面向桌面/平板布局，尚未做完整的移动端适配。
4. 支付、配送费计算和按距离自动派单未实现；订单仅允许管理员删除已完成、已驳回或已取消的订单，进行中的订单不可物理删除。
