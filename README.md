# 图书管理系统 · 前后端作业

Vue 3 + Element Plus（前端） / Spring Boot 3 + Spring Security + JWT（后端）。

## 三次提交计划

| 版本 | 内容 | 状态 |
|---|---|---|
| **v1 初版** | 后端练习 1～8（BCrypt / 注册 / UserDetails / 过滤器链 / 登录 / JWT / JWT 过滤器 / 当前用户）全部完成；前端从 Session 认证改造为 JWT 认证；33 个后端测试全绿 | ✅ 本次提交 |
| v2 | 图书列表真正分页、搜索防抖；新增管理员角色（ROLE_ADMIN 才能新建图书）；统一错误提示 | 待做 |
| v3 | 完善文档与接口说明、补充 Postman 用例、CI 与部署说明 | 待做 |

## 目录结构

```
session-hw/
├── backend/                 # Spring Boot 3.5.8 + Spring Security + JWT（jjwt 0.12.3）
│   ├── src/main/java/org/example/
│   │   ├── config/          # SecurityConfig / CustomUserDetailsService / JwtAuthenticationFilter
│   │   ├── controller/      # AuthController（注册/登录/当前用户）、BookController（CRUD）
│   │   ├── service/         # UserService、BookService
│   │   ├── dao/             # JdbcTemplate 实现
│   │   └── util/JwtUtil.java
│   ├── src/main/resources/  # application.properties、schema.sql
│   └── src/test/java/org/example/exercise/   # 练习 1～8 的测试（共 33 个用例）
└── frontend/                # Vue 3 + Element Plus + Vite
    └── src/
        ├── api/             # http.js（axios 实例 + JWT 拦截器）、auth.js、books.js
        └── components/      # Login.vue、Register.vue
```

## 功能

- 注册：密码用 BCrypt 加密后入库（数据库里看不到明文）
- 登录：校验用户名密码，成功后返回 JWT（有效期 24 小时）
- 鉴权：所有 `/books` 接口必须带 `Authorization: Bearer <token>`，否则 401
- 图书：列表 / 按名称模糊搜索 / 新增 / 编辑 / 删除
- 前端：token 存 localStorage，刷新页面自动校验（`/auth/current`），过期自动回登录页

## 环境要求

- JDK 17
- Maven 3.9+
- Node.js 18+
- MySQL 5.7+（本次在 MySQL 5.7.44 上验证）

## 后端启动

```bash
# 1. 建库
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS springtest DEFAULT CHARACTER SET utf8mb4;"

# 2. 建表
mysql -uroot -p springtest < backend/src/main/resources/schema.sql

# 3. 改数据库账号密码：backend/src/main/resources/application.properties
#    spring.datasource.username=root
#    spring.datasource.password=你的密码

# 4. 跑测试（33 个用例）
cd backend && mvn test

# 5. 启动（默认 8080，访问前缀 /restCase2）
mvn spring-boot:run
```

> 测试会往 `users` 表插入 `t_` 开头的临时用户，清理：
> `DELETE FROM users WHERE username LIKE 't\_%';`

## 前端启动

```bash
cd frontend
npm install
npm run dev      # http://localhost:3000（已配置代理 /restCase2 → localhost:8080）
```

## 接口

| 方法 | 路径 | 说明 | 是否需要 token |
|---|---|---|---|
| POST | `/restCase2/auth/register` | 注册 `{username,password,email}` | 否 |
| POST | `/restCase2/auth/login` | 登录，返回 `{success,message,username,token}` | 否 |
| POST | `/restCase2/auth/logout` | 登出（JWT 无状态，客户端删 token 即可） | 是 |
| GET | `/restCase2/auth/current` | 当前登录用户 `{success,username,authenticated}` | 是 |
| GET | `/restCase2/books` | 图书列表 | 是 |
| GET | `/restCase2/books/name?name=xx` | 按名称模糊搜索 | 是 |
| POST | `/restCase2/books` | 新增图书（需要 `ROLE_ADMIN`） | 是 |
| PUT | `/restCase2/books/{id}` | 修改图书 | 是 |
| DELETE | `/restCase2/books/{id}` | 删除图书（需要 `book:delete`） | 是 |

## 已知限制（v2 会处理）

1. 普通用户只有 `ROLE_USER`，所以前端「新建」按钮会返回 403 —— v2 增加管理员账号/角色。
2. 图书列表的分页控件只显示了总数，数据没有真正按页切片 —— v2 修。
3. 搜索没有防抖，连续输入会连续请求 —— v2 修。
