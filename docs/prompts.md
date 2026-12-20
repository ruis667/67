# AI 使用说明与核心 Prompt

> 任务书 5.3 第 14 项要求：说明用了哪些 AI 工具、用在哪些模块，并给出生成核心代码的 prompt 原文。
> 本文件如实记录，供老师核对；AI 生成的代码都经过人工 review 与测试验证。

## 一、使用的工具

| 工具 | 用途 |
| --- | --- |
| DeepSeek / Claude 系列代码助手（通过 IDE 插件与命令行分别使用） | 生成后端骨架、补单元测试、写 README 与图表草稿、排查编译/运行错误 |
| 人工 | 确定业务模型与状态机、设计 RBAC 权限矩阵、逐条 review、修复边界问题、跑测试 |

## 二、核心 Prompt 原文

### 1）认证（JWT 注册 / 登录 / 退出）

> 这是一个 Spring Boot 3.5 + Spring Security 6 的外卖点单系统。
> 请实现 JWT 认证：注册（用户名唯一、密码 BCrypt 入库、密码必须含字母和数字）、
> 登录（失败统一提示「用户名或密码错误」）、退出（把当前 token 的 jti 加入黑名单，
> 退出后拿旧 token 调任何接口必须 401）。
> 要求：无状态（不建 Session）；过滤器里每次请求都从数据库重新加载用户与权限；
> 任何接口都不能返回 password 字段。给出一份可直接编译的实现，并说明关键代码位置。

**对应代码**：`backend/src/main/java/org/example/`
- `controller/AuthController.java`
- `util/JwtUtil.java`
- `security/TokenBlacklist.java`
- `config/JwtAuthenticationFilter.java`、`config/SecurityConfig.java`

**人工修改**：
- 发现「Base64 末尾补位不唯一」会导致篡改签名被误判合法 → 在 `JwtUtil` 增加规范化校验；
- 退出黑名单补上过期清理，避免内存无限增长；
- 统一错误提示，不再区分账号不存在 / 密码错误。

### 2）RBAC 权限校验（角色 × 权限矩阵）

> 系统需要 RBAC：users / roles / permissions / user_roles / role_permissions 五张表，
> 支持一人多角色。权限细分到接口级（如 order:create、dish:delete），
> 在 Controller 上用 @PreAuthorize 校验；权限必须来自数据库，不能写死在代码里。
> 管理员修改角色权限后，该角色用户**不需要重新登录**，下一次请求就按新权限执行。
> 另外做数据归属校验：顾客只能查看/取消自己的订单，越权返回 403。

**对应代码**：
- `backend/src/main/java/org/example/dao/RbacDao.java`、`dao/RbacDaoImpl.java`
- `backend/src/main/java/org/example/config/CustomUserDetailsService.java`（每请求重算 authorities）
- `backend/src/main/java/org/example/controller/*Controller.java` 上的 `@PreAuthorize`
- `backend/src/main/java/org/example/service/OrderService.java`（归属校验）

**人工修改**：
- 删掉 AI 初稿里「权限写死在常量类」的做法，改为查 `role_permissions`；
- 补上注册角色限制：公开注册只能为 CUSTOMER 或 RIDER，ADMIN / MERCHANT 只能由管理员分配；
- 补数据归属校验（AI 初稿只做了 URL 级鉴权）。

### 3）核心业务流程（订单状态机）

> 商家点单的订单状态：PENDING（待接单）→ ACCEPTED（备餐中）→ COMPLETED（已完成）；
> PENDING 还可以 REJECTED（驳回，必须填原因）或 CANCELLED（顾客取消）。
> 非法跳转必须被后端拒绝（返回 409），例如把已完成的单再接一次。
> 金额必须由后端按数据库价格计算，不能信任前端传的 totalAmount；
> 用条件更新（WHERE status = ?）避免两个员工同时操作同一单。
> 请给出 Service 层实现和对应的 MockMvc 测试。

**对应代码**：
- `backend/src/main/java/org/example/domain/OrderStatus.java`（状态机集中定义）
- `backend/src/main/java/org/example/service/OrderService.java`
- `backend/src/test/java/org/example/OrderFlowTest.java`

**人工修改**：
- 订单号初稿用「秒级时间戳 + 3 位随机数」，并发下会撞唯一索引 → 改为时间戳 + UUID 前 8 位；
- 补「菜品已下架 / 不存在 / 数量越界」的校验与对应测试。

## 三、AI 没有做的事

- 没有代替完成数据库部署、没有绕过任何权限校验；
- 没有生成虚假的测试结果或覆盖率数据（截图来自真实运行）；
- README 里的架构图、ER 图、RBAC 矩阵由人工核对后定稿。
