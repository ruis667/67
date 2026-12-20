# 外卖点单系统（Vue 3 + Spring Boot 3 + Spring Security + JWT）

> 课程作业 · 前后端分离 · RBAC 权限管理

使用说明：下载解压后点击start-simple.bat

## 一、组名与分工

| 项目 | 内容 |
| --- | --- |
| 组名 | `____`（请填写） |
| 题目 | 外卖点单系统 |
| 成员 | `____`（姓名 + 学号） |

| 成员 | 负责模块 | 具体工作 |
| --- | --- | --- |
| `____` | 后端 · 认证与安全 | Spring Security 配置、JWT 签发/校验/注销黑名单、BCrypt、异常处理 |
| `____` | 后端 · 业务 | 菜品/订单 DAO 与 Service、订单状态机、分页搜索、RBAC 权限矩阵 |
| `____` | 前端 | Vue 3 + Element Plus 页面、axios 拦截器、按权限渲染菜单、购物车与订单操作 |
| `____` | 测试与文档 | 后端测试、JaCoCo 覆盖率、README / 演示脚本 |
| 宋永凯（24219111236） | 后端 · 库存 / 配送 / 客服 | 菜品库存与售罄（下单扣减、取消回补、防超卖）、下单必填配送地址、订单留言（顾客 / 商家 / 外卖员三方沟通与未读提醒）、外卖员角色（接配送单、确认送达），以及对应的 17 个单元测试与数据库升级脚本 |

> 分工表按评分要求与「演示顺序」一致：先讲架构与 RBAC，再演示认证、权限、业务、测试。

## 二、题目解决什么问题、给谁用

电话、微信订外卖容易漏单记错，商家不知道哪些菜快卖完了，顾客也查不到自己的订单进度。
本系统把「看菜单 → 下单 → 商家接单 → 送达 / 驳回」搬到线上：

- **顾客**：手机上看今日菜单、搜索菜品、加入购物车下单（必须填写配送地址）、看订单状态、取消待接单的订单；
- **商家**：看到全部订单，接单、确认送达、或填原因驳回（售罄）；
- **外卖员**：在「配送订单」里接下商家已接单的订单，送达后确认送达；
- **客服留言**：顾客、商家、外卖员可以在每一笔订单下留言沟通（例如「放在门口就行」「预计 10 分钟送达」），有未读提醒；
- **管理员**：管理菜品（增删改、上下架）、管理用户角色（RBAC）。

### 系统角色（4 个）

| 角色 | 代码 | 说明 |
| --- | --- | --- |
| 顾客 | `CUSTOMER` | 注册后的默认角色，只能下单、看/取消自己的订单 |
| 商家 | `MERCHANT` | 看全部订单、接单、送达、驳回 |
| 外卖员 | `RIDER` | 看待配送订单、接配送单、确认送达；注册时可自选 |
| 管理员 | `ADMIN` | 菜品管理 + 用户角色管理 + 订单管理 |

演示账号（应用启动时自动创建，密码都是 `abc123`）：

| 账号 | 角色 |
| --- | --- |
| `customer` | CUSTOMER |
| `rider` | RIDER（外卖员） |
| `merchant` | MERCHANT |
| `admin` | ADMIN |

## 界面预览

![登录页](docs/screenshots/login.png)

> 页面切换做了淡入+位移转场，卡片入场、待接单状态呼吸灯等微交互见 rontend/src/styles/animations.css。

## 三、技术栈

| 层 | 技术 |
| --- | --- |
| 前端 | Vue 3（Composition API）+ Element Plus + Axios + Vite |
| 后端 | Spring Boot 3.5、Spring Security 6.5、Spring JDBC（JdbcTemplate） |
| 认证 | JWT（jjwt 0.12.3，HS512）+ BCrypt 密码加密 + 注销黑名单 |
| 数据库 | MySQL 5.7（utf8mb4） |
| 测试 | JUnit 5 + MockMvc（87 个用例）+ JaCoCo 覆盖率 |

## 四、系统架构图

```mermaid
flowchart LR
    subgraph Browser["浏览器（Vue 3 + Element Plus）"]
        UI[页面：点单 / 我的订单 / 订单管理 / 配送订单 / 菜品管理 / 用户管理]
        AX[axios 实例<br/>请求自动带 Authorization: Bearer token<br/>401 → 清 token 回登录页]
        UI --> AX
    end

    subgraph Server["Spring Boot 3（/restCase2）"]
        F[JwtAuthenticationFilter<br/>解析 token → 查黑名单 → 加载用户权限]
        S[SecurityFilterChain<br/>/auth/register、/auth/login 放行<br/>其余需登录]
        C[Controller<br/>@PreAuthorize 权限校验]
        SV[Service<br/>业务校验 + 订单状态机]
        D[DAO<br/>JdbcTemplate]
        F --> S --> C --> SV --> D
    end

    DB[(MySQL<br/>users / dishes / orders / order_items / order_messages)]
    AX -- HTTPS --> F
    D --> DB
```

### 后端分层

| 层 | 包 | 职责 |
| --- | --- | --- |
| 接入/安全 | `config` | SecurityFilterChain、JWT 过滤器、UserDetailsService、演示数据初始化 |
| 控制层 | `controller` | 路由、参数接收、`@PreAuthorize` 权限声明 |
| 业务层 | `service` | 参数校验、业务规则、订单状态机、事务 |
| 数据层 | `dao` | JdbcTemplate 拼接参数化 SQL、分页、行mapper |
| 领域/DTO | `domain`、`dto` | 实体、分页结果、下单请求 |
| 横切 | `security`、`exception` | RBAC 矩阵、当前用户、token 黑名单、统一异常处理 |

## 五、ER 图

```mermaid
erDiagram
    USERS ||--o{ ORDERS : "下单"
    ORDERS ||--|{ ORDER_ITEMS : "包含"
    DISHES ||--o{ ORDER_ITEMS : "被点"

    USERS {
        int id PK
        varchar username UK
        varchar password "BCrypt 密文"
        varchar nickname
        varchar role "CUSTOMER/MERCHANT/ADMIN"
        timestamp created_at
    }
    DISHES {
        int id PK
        varchar name
        varchar category
        decimal price
        varchar description
        varchar status "ON_SALE/OFF_SALE"
        int stock "剩余份数，-1 不限量"
    }
    ORDERS {
        int id PK
        varchar order_no UK
        int user_id FK
        varchar status "PENDING/ACCEPTED/COMPLETED/REJECTED/CANCELLED"
        decimal total_amount
        varchar remark
        varchar address "配送地址"
        varchar reject_reason
        int rider_id FK "接单的外卖员，可空"
        timestamp created_at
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
        int sender_id "发消息的用户"
        varchar sender_name "昵称快照"
        varchar sender_role "CUSTOMER/MERCHANT/RIDER/ADMIN/SYSTEM"
        varchar content "最多 500 字"
        timestamp created_at
    }
    ORDER_MESSAGE_READS {
        int order_id PK
        int user_id PK
        int last_read_id "该用户在这笔订单里读到的位置"
    }
    ORDERS ||--o{ ORDER_MESSAGES : "留言"
    ORDERS ||--o{ ORDER_MESSAGE_READS : "已读位置"
```

> 明细表故意保存了 `dish_name` / `price` 快照：菜品改价或删除，历史订单金额不受影响。

## 六、RBAC 设计

### 角色 × 权限矩阵

| 权限 | 说明 | CUSTOMER | MERCHANT | RIDER | ADMIN |
| --- | --- | :---: | :---: | :---: | :---: |
| `dish:read` | 查看菜单/菜品 | ✅ | ✅ | ❌ | ✅ |
| `dish:create` | 新增菜品 | ❌ | ❌ | ❌ | ✅ |
| `dish:update` | 修改/上下架菜品 | ❌ | ❌ | ❌ | ✅ |
| `dish:delete` | 删除菜品 | ❌ | ❌ | ❌ | ✅ |
| `order:create` | 下单 | ✅ | ❌ | ❌ | ❌ |
| `order:read:self` | 查看自己的订单 | ✅ | ❌ | ❌ | ❌ |
| `order:read:all` | 查看全部订单 | ❌ | ✅ | ❌ | ✅ |
| `order:accept` | 接单 | ❌ | ✅ | ❌ | ✅ |
| `order:complete` | 商家确认送达 | ❌ | ✅ | ❌ | ✅ |
| `order:reject` | 驳回订单 | ❌ | ✅ | ❌ | ✅ |
| `order:cancel` | 取消自己的待接单订单 | ✅ | ❌ | ❌ | ❌ |
| `order:read:deliver` | 查看待配送订单 | ❌ | ❌ | ✅ | ✅ |
| `order:grab` | 接配送单 | ❌ | ❌ | ✅ | ✅ |
| `order:deliver` | 外卖员确认送达 | ❌ | ❌ | ✅ | ✅ |
| `message:read` | 查看订单留言 | ✅ | ✅ | ✅ | ✅ |
| `message:send` | 发送订单留言 | ✅ | ✅ | ✅ | ✅ |
| `user:read` | 查看用户列表 | ❌ | ❌ | ❌ | ✅ |
| `user:role` | 修改用户角色 | ❌ | ❌ | ❌ | ✅ |

矩阵存在数据库里（`roles` / `permissions` / `role_permissions` / `user_roles` 四张表 + `users`，共 5 张 RBAC 表），不写死在代码中；`/roles` 接口返回的就是这张表的数据，改完权限对已登录用户下一次请求即生效。

### 权限在哪里校验（三层）

1. **URL 级**：`SecurityConfig` —— 只放行 `/auth/register`、`/auth/login`，其余未登录直接 401；
2. **方法级**：Controller 上的 `@PreAuthorize("hasAuthority('…')")` —— 角色没有该权限 → 403；
3. **数据级**：Service 里的归属校验 —— 例如顾客 A 想看/取消顾客 B 的订单，即使 URL 校验通过也会 403。

> 认证失败 401、授权不足 403、状态冲突 409、非法输入 400，全部由 `GlobalExceptionHandler` 统一成 `{success:false,message}`。

### 「管理员改角色即时生效」怎么做到的

- JWT 里只放用户名（`sub`）和角色（只给前端展示用）；
- `JwtAuthenticationFilter` **每个请求**都重新 `loadUserByUsername`，按数据库里的最新 `role` 从矩阵算出权限；
- 所以管理员改完角色，对方**不重新登录**，下一次请求就按新权限执行。

## 七、核心业务流程（订单状态机）

```mermaid
stateDiagram-v2
    [*] --> PENDING: 顾客下单
    PENDING --> ACCEPTED: 商家接单
    PENDING --> REJECTED: 商家驳回（必填原因）
    PENDING --> CANCELLED: 顾客取消
    ACCEPTED --> COMPLETED: 确认送达（外卖员，或商家）
    COMPLETED --> [*]
    REJECTED --> [*]
    CANCELLED --> [*]
```

非法跳转（如「待接单」直接完成、把已完成单再驳回）统一返回 **409 Conflict**；
并且更新语句带 `WHERE status = ?` 条件，防止两个商家同时操作同一单。

外卖员配送不新增状态：商家接单后订单进入 ACCEPTED，外卖员即可接下这单配送（`rider_id` 记录是谁接的）；送达后由外卖员点「确认送达」，订单变为 COMPLETED。商家仍可直接确认送达（自配送的情况）。
抢单同样是一条带条件的 `UPDATE … WHERE status = 'ACCEPTED' AND rider_id IS NULL`，两个外卖员同时点接单时只有一个成功，另一个得到 **409**。

## 接口文档（Swagger UI）

启动后端后直接打开：

- Swagger UI：`http://localhost:8080/restCase2/swagger-ui/index.html`
- OpenAPI JSON：`http://localhost:8080/restCase2/v3/api-docs`

除注册/登录外，接口都需要 `Authorization: Bearer <token>`；在 Swagger 页面右上角 **Authorize** 里填 token 即可在线调试。
## 八、接口一览

> 基础路径 `http://localhost:8080/restCase2`，除注册/登录外都要带 `Authorization: Bearer <token>`。

| 方法 | 路径 | 权限 | 说明 |
| --- | --- | --- | --- |
| POST | `/auth/register` | 公开 | 注册（默认 CUSTOMER；可在 body 里传 `"registerAs":"RIDER"` 注册成外卖员；商家/管理员只能由管理员分配） |
| POST | `/auth/login` | 公开 | 登录，返回 token + role + permissions |
| POST | `/auth/logout` | 登录 | 注销（当前 token 进黑名单，之后 401） |
| GET | `/auth/current` | 登录 | 当前用户、角色、权限 |
| GET | `/dishes?keyword=&category=&page=&size=&onSaleOnly=` | `dish:read` | 菜品分页 + 搜索 |
| GET | `/dishes/{id}` | `dish:read` | 菜品详情（含 `stock`、`soldOut`） |
| POST | `/dishes` | `dish:create` | 新增菜品 |
| PUT | `/dishes/{id}` | `dish:update` | 修改 / 上下架 / 设置库存（不传 `stock` 则保持原值） |
| DELETE | `/dishes/{id}` | `dish:delete` | 删除菜品 |
| POST | `/orders` | `order:create` | 下单（必须填写 `address` 配送地址；金额由后端按数据库价格计算；扣库存，不足返回 409） |
| GET | `/orders/my?status=&keyword=&page=&size=` | `order:read:self` | 我的订单 |
| GET | `/orders?status=&keyword=&page=&size=` | `order:read:all` | 全部订单 |
| GET | `/orders/{id}` | 本人 / 接单的外卖员或 `order:read:all` | 订单详情（看别人的 → 403） |
| POST | `/orders/{id}/accept` | `order:accept` | 接单 |
| POST | `/orders/{id}/complete` | `order:complete` | 确认送达 |
| POST | `/orders/{id}/reject` | `order:reject` | 驳回，body `{"reason":"…"}` |
| POST | `/orders/{id}/cancel` | `order:cancel` | 取消（只能取消自己的待接单） |
| GET | `/orders/deliverable` | `order:read:deliver` | 外卖员工作台：`{ available: 可接的配送订单, mine: 我接的配送订单 }` |
| POST | `/orders/{id}/grab` | `order:grab` | 外卖员接配送单（订单必须已接单且无人配送，否则 409） |
| POST | `/orders/{id}/deliver` | `order:deliver` | 外卖员确认送达（只能确认自己接的单） |
| GET | `/orders/{id}/messages` | `message:read` | 某笔订单的全部留言（打开即标记为已读） |
| POST | `/orders/{id}/messages` | `message:send` | 在某笔订单下留言，body `{"content":"…"}`（1~500 字） |
| GET | `/orders/messages/unread` | `message:read` | 未读留言数：`{ "订单id": 条数, … }` |
| GET | `/users?keyword=&role=&page=&size=` | `user:read` | 用户分页 |
| PUT | `/users/{id}/role` | `user:role` | 改角色，body `{"role":"MERCHANT"}` |
| GET | `/users/roles` | `role:read` | 角色 × 权限矩阵（给前端/演示用） |
| POST | `/users` | `user:manage` | 新增用户（可指定角色） |
| PUT | `/users/{id}` | `user:manage` | 修改昵称 / 启用状态 |
| DELETE | `/users/{id}` | `user:manage` | 删除用户（不能删自己） |
| PUT | `/users/{id}/enabled` | `user:manage` | 禁用 / 启用（禁用后无法登录） |
| PUT | `/users/{id}/roles` | `user:role` | 分配角色（支持一人多角色） |
| GET | `/roles` | `role:read` | 角色列表（含各自权限） |
| POST | `/roles` | `role:manage` | 新增角色 |
| PUT | `/roles/{id}` | `role:manage` | 修改角色 |
| PUT | `/roles/{id}/permissions` | `role:manage` | 给角色分配权限 |
| DELETE | `/roles/{id}` | `role:manage` | 删除角色（仍有人使用则 409） |
| GET | `/announcements?keyword=&page=&size=` | `announcement:read` | 公告分页（顾客只看已发布） |
| GET | `/announcements/{id}` | `announcement:read` | 公告详情 |
| POST | `/announcements` | `announcement:manage` | 发布公告 |
| PUT | `/announcements/{id}` | `announcement:manage` | 修改 / 隐藏公告 |
| DELETE | `/announcements/{id}` | `announcement:manage` | 删除公告 |

## 九、运行步骤

### 0. 一键启动（推荐给演示用）

数据库准备好之后（见下面第 1 步），**双击仓库根目录的 `start.bat`**：

- 自动挑一个没被占用的端口（默认 8080/3000，被占用就自动往后找，比如 Steam 占了 8080 会用 8081）
- 自动用 Maven Wrapper 启动后端（不需要本机装 Maven，只要有 JDK 17）
- 等后端就绪后启动前端，并自动打开 http://localhost:3000
- 关闭：双击 `stop.bat`（按端口精确结束，不会误杀别的 java/node）

端口被占用时可以换一个：

```bat
set APP_PORT=8081
start.bat
```

> 这只是「运行说明可复现」那 2 分的便利脚本，**不替代**核心功能、测试和 RBAC —— 答辩时老师仍会逐条验接口。

### 0.5 Docker 一键启动（可选，三个容器）

装了 Docker Desktop 的机器可以直接：

```bash
cp .env.example .env        # Windows 用 copy .env.example .env，然后填写 DB_PASSWORD 和 JWT_SECRET
docker compose up -d --build
# 前端 http://localhost:3000   后端 http://localhost:8080/restCase2
```

- 启动前必须先在 `.env` 里填写 `DB_PASSWORD` 和 `JWT_SECRET`（`.env` 已被 `.gitignore` 忽略），否则 `docker compose` 会直接报错退出，不会用默认密码启动
- `mysql` 容器首次启动会自动执行 `schema.sql` + `data.sql`
- `backend` 等 MySQL healthcheck 通过后启动
- `frontend` 用 Nginx 托管静态文件，并把 `/restCase2` 反向代理到后端
### 1. 数据库

```bash
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS springtest DEFAULT CHARACTER SET utf8mb4;"
mysql -uroot -p --default-character-set=utf8mb4 springtest < backend/src/main/resources/schema.sql
mysql -uroot -p --default-character-set=utf8mb4 springtest < backend/src/main/resources/data.sql

> 已经按旧版本建过库的电脑：不用重建，执行一次升级脚本即可（改名角色/账号，并给订单表增加配送地址）：
>
> ```bash
> mysql -uroot -p --default-character-set=utf8mb4 springtest < docs/sql/upgrade-to-delivery.sql
> ```
>
> 合并「订单留言 + 外卖员」之后的版本（增加了留言表、外卖员角色和订单表的 `rider_id` 列），再执行一次（可重复执行）：
>
> ```bash
> mysql -uroot -p --default-character-set=utf8mb4 springtest < docs/sql/upgrade-to-customer-service.sql
> ```
```

**配置密码和密钥（只做一次，必做）**：仓库里不保存任何数据库密码和 JWT 密钥，它们只从环境变量 `DB_PASSWORD`、`JWT_SECRET` 读取。在本机新建仓库根目录的 `application-local.yml`（已被 `.gitignore` 忽略，不会提交），内容如下：

```yaml
# 本机私有配置，不要提交到仓库
DB_PASSWORD: "你的 MySQL 密码"
JWT_SECRET: "至少 32 个字符的随机字符串，可用 openssl rand -base64 48 生成"
```

后端在 `backend/` 目录下启动，会自动向上找到仓库根目录的这个文件；不建该文件而直接设置同名环境变量也可以。缺少任意一项、或 `JWT_SECRET` 不足 32 个字符时，后端会启动失败并给出提示。各变量含义见 [`.env.example`](.env.example)。

> Windows 下务必带 `--default-character-set=utf8mb4`，否则中文种子数据会按 GBK 解读成乱码。

### 2. 后端

```bash
cd backend
mvn spring-boot:run        # 8080，前缀 /restCase2
```

启动时会由 `DemoDataSeeder` 自动创建 `admin / merchant / customer / rider` 四个演示账号（密码 `abc123`）。

### 3. 前端

```bash
cd frontend
npm install
npm run dev                # http://localhost:3000，已代理 /restCase2 → 8080
```

### 4. 测试与覆盖率

**先建测试库（只做一次）**：单元测试连的是独立的 `springtest_test` 库，不会动演示库 `springtest`。这个库需要事先建好，否则 `mvn test` 会报「Unknown database 'springtest_test'」：

```bash
mysql -uroot -p < docs/sql/create-test-db.sql
# 等价于：CREATE DATABASE IF NOT EXISTS springtest_test DEFAULT CHARACTER SET utf8mb4;
```

库里不需要建表，每次运行 `mvn test` 都会自动重建全部表并灌入种子数据。数据库密码同样从 `DB_PASSWORD` 读取（见第 1 步的 `application-local.yml`）。

测试与项目 SQL 已在 **MySQL 5.7.44 和 8.0** 上各完整运行过一遍，两个版本都可以运行（SQL 写法保持 5.7 兼容，不使用 8.0 才支持的语法）。

**MySQL 不在默认的 `localhost:3306`**（例如用 Docker Compose 启动，映射到 3307）时，用环境变量 `TEST_DB_URL` 指向测试库：

```bash
# Git Bash / Linux / macOS
TEST_DB_URL="jdbc:mysql://localhost:3307/springtest_test?characterEncoding=utf8&allowPublicKeyRetrieval=true&useSSL=false" mvn test
```

```bat
:: Windows CMD
set TEST_DB_URL=jdbc:mysql://localhost:3307/springtest_test?characterEncoding=utf8&allowPublicKeyRetrieval=true&useSSL=false
mvn test
```

**运行测试与覆盖率**：

```bash
cd backend
mvn test                                  # 87 个用例
mvn jacoco:report                         # 覆盖率报告
start target/site/jacoco/index.html       # Windows 打开报告
```

当前覆盖率（87 个用例）：**行覆盖 79.9%（1109/1388）· 分支覆盖 56.5%（329/582）· Service 层行覆盖 71.7%（301/420）**。

![覆盖率报告](docs/screenshots/coverage.png)

## 十、演示脚本（按评分表逐条）

| 环节 | 怎么做 | 预期 |
| --- | --- | --- |
| 开场 | 打开 README 的「组名与分工」「系统角色」 | — |
| 架构 | README 的架构图 + 分层表 + ER 图 | — |
| 认证 | 前端注册新用户 → 登录 → 点「退出登录」 | 退出后自动回登录页 |
| 认证 | 用**退出前**的 token 调接口：<br/>`curl -H "Authorization: Bearer <旧token>" localhost:8080/restCase2/dishes` | **401**（黑名单生效） |
| 权限 | 分别用 `customer` / `merchant` 登录，看顶部菜单不同 | 顾客看不到「订单管理」，商家看不到「菜品管理」 |
| 权限 | `curl -X POST …/dishes -H "Authorization: Bearer <顾客token>" -d '…'` | **403** |
| 权限 | 顾客 B 查顾客 A 的订单 `GET /orders/{A的单号}` | **403**（改/看别人的数据被拦截） |
| 权限 | 管理员在「用户管理」把某顾客改成商家 | 对方**不重新登录**，下一次请求即可接单 |
| 业务 | 顾客下单 → 商家接单 → 外卖员 `rider` 登录，在「配送订单」接单 → 确认送达 | 状态 PENDING → ACCEPTED → COMPLETED；顾客「我的订单」里能看到外卖员 |
| 客服 | 顾客在「我的订单」点「留言」提问 → 换 `merchant` 登录，「订单管理」的留言按钮出现未读角标 → 回复 | 顾客端顶部「我的订单」出现未读角标，打开后角标消失 |
| 客服 | 外卖员接单后打开这笔订单的留言 | 自动出现一条系统通知「外卖员已接单」 |
| 权限 | 两个外卖员对同一笔订单先后点「接单」 | 第二个得到 **409**（配送单不能被重复接走） |
| 业务 | 商家驳回并填原因 | REJECTED，顾客端能看到驳回原因 |
| 业务 | 顾客取消已接单的订单 | **409**（非法状态跳转被后端拒绝） |
| 业务 | 下单时把数量改成 0 / 999 | **400**（非法输入被后端拒绝） |
| 业务 | 下单时不填配送地址 | **400**（提示“请填写配送地址”） |
| 业务 | 菜品列表翻页、搜索「红烧」 | 分页与搜索生效 |
| 测试 | `mvn test` 现场跑 | 87 个用例全绿 |
| 测试 | 打开 `target/site/jacoco/index.html` | 覆盖率报告 |
| AI | 见下一节 | — |

### 必测场景对应用例

| 场景 | 用例类 |
| --- | --- |
| 认证 / 注销后旧 token 401 | `AuthTest` |
| 403 越权（顾客碰菜品、碰用户、接单） | `RbacTest` |
| 看/改别人的数据被拦截 | `OwnershipTest` |
| 改角色即时生效 | `RoleChangeTest` |
| 订单状态机与非法跳转 409 | `OrderFlowTest` |
| 分页与搜索 | `PaginationSearchTest` |
| 订单留言、未读数、越权看别人的留言 | `OrderMessageTest` |
| 外卖员注册、接配送单、确认送达 | `RiderTest` |

## 十一、AI 使用说明

> 完整的核心 prompt 原文见 [docs/prompts.md](docs/prompts.md)（按认证 / RBAC / 状态机三段，各自标注了对应代码与人工修改点）。

- **用了什么**：Claude / DeepSeek 系列大模型（代码助手），用于后端骨架生成、单元测试补全、README 结构与图表草稿。
- **一条核心 prompt**（原文）：

  > 这是一个 Spring Boot 3 + Vue 3 的外卖点单系统课程作业。请按「RBAC 角色×权限矩阵、下单→接单→完成/驳回状态机、分页搜索、越权 403、非法状态 409」的要求，补全后端 Service 与 Controller，并给出对应的 MockMvc 测试用例（覆盖认证、403、越权、状态机）。所有校验必须在后端完成，前端校验只算体验。

- **人做了什么**：确定角色与权限划分、状态机规则、数据库表结构；逐条 review 生成的代码；
  补「注销黑名单」「订单号唯一性」「明细价格快照」三处 AI 初稿没考虑到的细节；跑测试并修复失败用例。
- **AI 没做什么**：没有代替完成数据库部署、没有绕过权限校验、没有生成虚假的测试结果。

## 十二、已知限制 / 可以继续做的

1. token 黑名单存在内存里，重启服务即清空（真实项目应放 Redis，并设置与 token 相同的过期时间）。
2. 支付、配送费、按距离指派外卖员属于可以继续做的方向；订单留言用每 5 秒轮询刷新（没有用 WebSocket），页面不打开时不会推送通知。
3. 前端未做移动端适配（当前按桌面/平板布局）。

### 库存规则

- 菜品的 `stock` 表示剩余份数：`-1` 为不限量，`0` 为已售罄；售罄的菜不出现在「只看在售」列表里，也不能下单。
- 下单时按份数扣库存，库存不足返回 **409**；取消、驳回订单时库存自动回补；接单、确认送达后库存不再回补。
- 扣库存用一条带条件的 `UPDATE`（`stock >= quantity`）完成，并发下单不会超卖。
- 管理员可在「菜品管理」里修改库存；修改菜品时不传 `stock` 则保持原值。

### 客服留言与外卖员规则

- 只有这笔订单的当事人（下单的顾客、接了这单的外卖员）或商家 / 管理员才能看留言、发留言，其他人一律 **403**。
- 留言 1~500 字；未读数只统计「别人发的、我还没看过」的留言；打开留言窗口即视为已读。
- 外卖员只能接「商家已接单、且还没有外卖员」的订单；只能对自己接的订单确认送达。
- 注册时可以选择成为外卖员；也可以由管理员在「用户管理」里把某个用户改成外卖员。

## 十三、功能清单（按角色）

| 角色 | 已实现功能 | 主要接口 |
| --- | --- | --- |
| 游客 | 注册（可选「顾客」或「外卖员」身份）、登录 | `/auth/register`、`/auth/login` |
| 顾客 CUSTOMER | 看菜单（分页/搜索/只看在售）、看库存（售罄的菜不能点）、填写配送地址下单、我的订单（状态筛选、分页）、取消待接单订单、查看公告、查看外卖员、在订单下留言与查看未读 | `/dishes`、`/orders`、`/orders/my`、`/orders/{id}/cancel`、`/orders/{id}/messages`、`/announcements` |
| 商家 MERCHANT | 全部订单（状态/关键字筛选）、接单、确认送达、驳回（必填原因）、查看外卖员、在订单下留言与查看未读、查看公告 | `/orders`、`/orders/{id}/accept|complete|reject`、`/orders/{id}/messages` |
| 外卖员 RIDER | 配送工作台（可接的配送订单 / 我的配送，每 5 秒刷新）、接配送单、确认送达、在订单下留言 | `/orders/deliverable`、`/orders/{id}/grab|deliver`、`/orders/{id}/messages` |
| 管理员 ADMIN | 上述全部 + 菜品增删改、上下架与库存、用户管理（增删改、禁用、分配多角色）、角色管理（增删改、分配权限）、公告发布/隐藏/删除、接口文档 | `/dishes`、`/users`、`/roles`、`/announcements`、`/swagger-ui/**` |
| 所有人 | 退出登录（旧 token 立即失效）、当前用户与权限、健康检查 | `/auth/logout`、`/auth/current`、`/health` |

> 未实现/已知问题见上一节「已知限制」。
