# backend · 外卖点单系统（Spring Boot 3）

完整说明见仓库根目录的 [README](../README.md)。

## 快速开始

```bash
# 1. 建库 + 建表
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS springtest DEFAULT CHARACTER SET utf8mb4;"
mysql -uroot -p springtest < src/main/resources/schema.sql

# 2. 改 application.properties 里的数据库账号密码

# 3. 跑测试（44 个用例 + JaCoCo 覆盖率）
mvn test
# 覆盖率报告：target/site/jacoco/index.html

# 4. 启动（8080，访问前缀 /restCase2）
mvn spring-boot:run
```

启动时 `DemoDataSeeder` 会自动创建演示账号：

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| admin | abc123 | ADMIN |
| merchant | abc123 | MERCHANT |
| customer | abc123 | CUSTOMER |

## 代码结构

```
src/main/java/org/example/
├── config/        SecurityConfig、JwtAuthenticationFilter、UserDetailsService、DemoDataSeeder
├── controller/    AuthController、DishController、OrderController、UserController
├── service/       DishService、OrderService、UserService（业务规则 + 状态机）
├── dao/           JdbcTemplate 实现（参数化 SQL、分页）
├── domain/        User、Dish、Order、OrderItem、OrderStatus
├── dto/           PageResult、OrderCreateRequest
├── security/      RolePermissions（角色×权限矩阵）、TokenBlacklist、CurrentUser
└── exception/     ApiException、GlobalExceptionHandler
```

## 权限

角色 × 权限矩阵在 `security/RolePermissions.java`，Controller 上用
`@PreAuthorize("hasAuthority('…')")` 校验，越权返回 403。
