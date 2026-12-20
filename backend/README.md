# backend · 外卖点单系统（Spring Boot 3）

完整说明、系统架构、RBAC 矩阵、接口列表和演示脚本见仓库根目录的 [README](../README.md)。

## 快速开始

```bash
# 1. 建演示库 + 建表 + 灌种子数据（在仓库根目录执行）
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS springtest DEFAULT CHARACTER SET utf8mb4;"
mysql -uroot -p --default-character-set=utf8mb4 springtest < backend/src/main/resources/schema.sql
mysql -uroot -p --default-character-set=utf8mb4 springtest < backend/src/main/resources/data.sql

# 2. 在仓库根目录配置本机密钥（application-local.yml，已被 .gitignore 忽略）
#    或设置同名环境变量 DB_PASSWORD、JWT_SECRET（至少 32 字节）

# 3. 首次跑测试前建测试库
mysql -uroot -p < docs/sql/create-test-db.sql

# 4. 运行全部测试和 JaCoCo 覆盖率（Windows 使用 mvnw.cmd）
cd backend
mvnw.cmd test
# 覆盖率报告：target/site/jacoco/index.html

# 5. 启动后端；默认端口 8080，接口前缀 /restCase2
mvnw.cmd spring-boot:run
```

启动时 `DemoDataSeeder` 会自动创建以下演示账号（密码均为 `abc123`，以 BCrypt 哈希入库）：

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| admin | abc123 | ADMIN |
| merchant | abc123 | MERCHANT |
| customer | abc123 | CUSTOMER |
| rider | abc123 | RIDER |

## 代码结构

```
src/main/java/org/example/
├── config/        SecurityConfig、JwtAuthenticationFilter、CustomUserDetailsService、
│                  RequiredSecretsChecker、OpenApiConfig、DemoDataSeeder
├── controller/    Auth / User / Role / Dish / Order / OrderMessage / Announcement / Health
├── service/       User、Role、Dish、Order、OrderMessage、Announcement
├── dao/           JdbcTemplate 实现（参数化 SQL、分页）
├── domain/        User、Role、Permission、Dish、Order、OrderItem、OrderMessage、OrderStatus、Announcement
├── dto/           ApiResponse、PageResult、OrderCreateRequest
├── vo/            UserVO、DishVO、OrderVO、RoleVO 等响应对象
├── security/      CurrentUser、TokenBlacklist、LoginAttemptService
├── util/          JwtUtil
└── exception/     ApiException、GlobalExceptionHandler
```

## 权限

角色与权限矩阵来自数据库的 `roles` / `permissions` / `user_roles` / `role_permissions` 四张表，不写死在代码里。Controller 上使用 `@PreAuthorize("hasAuthority('…')")` 校验；业务层负责数据归属校验。改角色或改权限后，用户下一次请求即按新权限执行。

## 测试

当前共 104 个测试用例，分布在 `src/test/java/org/example/`；测试类、必测场景与当前覆盖率见根目录 [README](../README.md)。
