# 图书管理系统：登录注册练习（Spring Security + JWT）

这是一个已经写好"图书增删改查"的后端项目，但**登录和注册功能被挖空了**。
你的任务是把它补完整，让系统支持：

- 注册：密码用 BCrypt 加密后存入数据库
- 登录：校验用户名和密码，成功后返回一个 **JWT token**
- 访问图书接口：必须在请求头里带上 token，否则返回 401

| 部分 | 说明 |
|---|---|
| Spring Security、UserService、密码加密（练习 1～5） | 课上学过的内容，**本次考察重点** |
| JWT（练习 6～8） | **新内容，需要自学**。请配合 [docs/JWT自学指南.md](docs/JWT自学指南.md) 边读边写 |

---

## 一、准备环境

1. 启动 MySQL，创建数据库：
   ```sql
   CREATE DATABASE IF NOT EXISTS springtest DEFAULT CHARACTER SET utf8mb4;
   ```
2. 在 `springtest` 库中执行 [src/main/resources/schema.sql](src/main/resources/schema.sql)，创建 `users` 和 `books` 两张表。
3. 打开 [src/main/resources/application.properties](src/main/resources/application.properties)，把数据库用户名和密码改成**你自己电脑上的**。
4. 用 IDEA 打开项目，等 Maven 依赖下载完成。

> 项目的访问前缀是 `/restCase2`，比如登录接口的完整地址是 `http://localhost:8080/restCase2/auth/login`。

---

## 二、整体流程（先看懂再动手）

```
【注册】
POST /auth/register ──▶ AuthController.register()（已写好）
                          └─▶ UserServiceImpl.register()           ← 练习 2
                                ├─ 用户名重复？→ 失败
                                ├─ passwordEncoder.encode(明文密码)  ← 练习 1 定义的加密器
                                └─ userDao.save() 存入数据库

【登录】
POST /auth/login ──▶ AuthController.login()                       ← 练习 5
                       ├─ authenticationManager.authenticate(用户名, 密码)
                       │     ├─ CustomUserDetailsService.loadUserByUsername()  ← 练习 3
                       │     └─ PasswordEncoder.matches(明文, 密文)
                       └─ jwtUtil.generateToken(username) → 返回 token     ← 练习 6

【访问受保护的接口】
GET /books
Header: Authorization: Bearer <token>
   │
   ▼
SecurityFilterChain（练习 4 配置）
   ├─ JwtAuthenticationFilter（练习 7）：校验 token → 把用户放进 SecurityContextHolder
   └─ 检查访问规则：已登录 → 放行；未登录 → 401
   │
   ▼
BookController
```

---

## 三、练习清单（请按顺序完成）

每个练习的具体要求都写在代码的 `// TODO 练习X` 注释里。在 IDEA 中可以通过底部的 **TODO** 面板快速找到所有待完成的位置。

| 练习 | 文件 | 内容 | 自测用的测试类 | 需要先读 |
|---|---|---|---|---|
| 1 | `config/SecurityConfig.java` | 定义 PasswordEncoder、AuthenticationManager | `Ex1_PasswordEncoderTest` | — |
| 2 | `service/UserServiceImpl.java` | 注入加密器、注册、校验密码 | `Ex2_RegisterTest` | — |
| 3 | `config/CustomUserDetailsService.java` | 根据用户名加载用户和权限 | `Ex3_UserDetailsServiceTest` | — |
| 4 | `config/SecurityConfig.java` | 过滤器链：关 CSRF、无状态、访问规则 | `Ex4_SecurityChainTest` | 4-2 读指南第 5 节 |
| 5 | `controller/AuthController.java` | 登录：认证 + 返回 token | `Ex5_LoginTest` | 5-2 读指南第 4 节 |
| 6 🆕 | `util/JwtUtil.java` | 生成、解析、校验 token | `Ex6_JwtUtilTest` | 指南第 1～4 节 |
| 7 🆕 | `config/JwtAuthenticationFilter.java` + `SecurityConfig.java` | JWT 过滤器，并加入过滤器链 | `Ex7_JwtFilterTest` | 指南第 5 节 |
| 8 🆕 | `controller/AuthController.java` | 获取当前登录用户 | `Ex8_CurrentUserTest` | 指南第 5 节 |

> **关于顺序：**
> - **练习 1 必须最先做。** 没做完之前项目启动时会报错 `TODO 练习1-1 ...`，这是正常的，提醒你从这里开始。
> - 练习 6 的测试**不需要启动项目、也不需要数据库**，想先熟悉 JWT 的话，可以在做完练习 1 之后穿插着做。

---

## 四、如何自测

### 方法 1：运行测试（推荐）

测试代码在 [src/test/java/org/example/exercise/](src/test/java/org/example/exercise/)。**不要修改测试代码**。

- **IDEA**：打开对应的测试类，点类名左边的绿色 ▶ 按钮运行。
- **命令行**：
  ```bash
  mvn test -Dtest=Ex2_RegisterTest
  ```

测试失败时，读一读失败信息（例如 `数据库里保存的是 BCrypt 密文，而不是明文`），它会告诉你哪里不对。

> ⚠ 除了 `Ex6_JwtUtilTest`，其他测试都会**连接你本机的 MySQL**，运行前要确保 MySQL 已经启动、表已经建好。
> 测试会往 `users` 表里插入用户名以 `t_` 开头的测试用户，做完练习后可以执行
> `DELETE FROM users WHERE username LIKE 't\_%';` 清理掉。

### 方法 2：用 Postman 手动测试

全部练习完成后，启动 `DemoApplication`，依次发送下面的请求：

**① 注册**
```
POST http://localhost:8080/restCase2/auth/register
Content-Type: application/json

{"username": "tom", "password": "123456", "email": "tom@test.com"}
```
预期：`{"success": true, "message": "注册成功"}`。去数据库看一看，密码应该是 `$2a$10$...` 这样的密文。

**② 登录**
```
POST http://localhost:8080/restCase2/auth/login
Content-Type: application/json

{"username": "tom", "password": "123456"}
```
预期：返回结果中有 `"token": "eyJhbGciOi..."`。**复制这个 token**，粘贴到 https://jwt.io 上看看里面有什么。

**③ 不带 token 访问图书**
```
GET http://localhost:8080/restCase2/books
```
预期：401，`未认证，请先登录`

**④ 带 token 访问图书**
```
GET http://localhost:8080/restCase2/books
Authorization: Bearer 这里粘贴你的token
```
（Postman 中也可以在 **Authorization** 标签页选择 **Bearer Token**，再粘贴 token。）
预期：200，返回图书列表。

**⑤ 获取当前用户**
```
GET http://localhost:8080/restCase2/auth/current
Authorization: Bearer 这里粘贴你的token
```
预期：`{"success": true, "username": "tom", ...}`

**⑥ 权限测试**：用 tom 的 token 调用 `POST /books` 新增图书，预期 **403**（tom 没有 `ROLE_ADMIN`）。

---

## 五、常见问题

| 现象 | 可能的原因 |
|---|---|
| 启动报错 `TODO 练习1-1 ...` | 还没完成练习 1 |
| 启动报错 `Communications link failure` | MySQL 没启动，或 `application.properties` 里的地址、账号、密码不对 |
| 注册、登录都返回 **403** | 没有关闭 CSRF（练习 4-1） |
| 注册、登录返回 **401** | 没有对 `/auth/register`、`/auth/login` 配置 `permitAll`（练习 4-3） |
| 注册时报 `NullPointerException`，指向 `passwordEncoder` | 练习 2-1 忘了加注入注解 |
| 注册成功了，但登录总是"用户名或密码错误" | 检查练习 3 返回的密码是不是数据库里的密文；检查注册和登录用的是不是同一个 PasswordEncoder |
| 带了 token 还是 401 | ① 请求头是不是 `Bearer ` 开头（注意有空格）；② 过滤器是否加入了过滤器链（练习 7-2）；③ 过滤器里是否调用了 `setAuthentication` |
| 带了 token，访问删除接口返回 403 | 过滤器中创建 Authentication 时没有传入 `userDetails.getAuthorities()` |
| 请求没有任何响应 | 过滤器里忘了调用 `filterChain.doFilter(request, response)` |
| jjwt 的方法有删除线，或者找不到方法 | 你照抄了老版本的教程，见 [JWT自学指南](docs/JWT自学指南.md) 第 4 节的"新旧写法对照表" |

---

## 六、提交要求

1. 所有 `Ex1` ~ `Ex8` 测试通过（截图）
2. Postman 手动测试 ①～⑥ 的截图
3. [docs/JWT自学指南.md](docs/JWT自学指南.md) 中每一节的 ❓ **自测题**和第 6 节**思考题**的答案（写在笔记本上或另交文档）
