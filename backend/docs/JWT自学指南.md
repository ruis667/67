# JWT 自学指南

> 这份指南配合 **练习 4-2、5-2、6、7、8** 使用。
> 不用一口气读完：每一节都标注了"读完这节可以做哪个练习"，**边读边写代码**效果最好。

| 章节 | 内容 | 读完可以做 | 预计时间 |
|---|---|---|---|
| 第 1 节 | 为什么需要 JWT | — | 15 分钟 |
| 第 2 节 | JWT 长什么样 | — | 20 分钟 |
| 第 3 节 | 签名：为什么 token 改不了 | — | 15 分钟 |
| 第 4 节 | 用 jjwt 生成和解析 token | 练习 6、练习 5-2 | 40 分钟 |
| 第 5 节 | JWT 在 Spring Security 中的位置 | 练习 4-2、练习 7、练习 8 | 40 分钟 |
| 第 6 节 | JWT 的缺点和安全注意事项 | 思考题 | 15 分钟 |

每一节的结构都是一样的：

- 📖 **阅读**：先读的资料
- 💡 **要点**：读完要记住的东西
- 🛠 **动手**：跟着做一遍
- ❓ **自测**：读完你应该能回答这些问题（写在笔记本上，老师可能会抽查）

---

## 第 1 节　为什么需要 JWT？

### 📖 阅读

- 阮一峰《JSON Web Token 入门教程》**第一、二部分**（中文，强烈推荐先读）
  https://www.ruanyifeng.com/blog/2018/07/json_web_token-tutorial.html

### 💡 要点

先回忆一下我们原来用的 **Session 登录**：

```
① 浏览器 ──用户名+密码──▶ 服务器
② 服务器验证通过，在【服务器内存】里创建一个 Session，记下"这个人是 tom"
③ 服务器 ──返回 Cookie: JSESSIONID=ABC123──▶ 浏览器
④ 之后每次请求，浏览器自动带上 JSESSIONID=ABC123
⑤ 服务器拿 ABC123 去内存里查，查到"是 tom"
```

关键点：**登录状态保存在服务器上**。这会带来几个问题：

1. **服务器多了就麻烦**：用户登录时请求落在服务器 A，Session 存在 A 上；下一次请求被分到服务器 B，B 上查不到这个 Session，用户就"掉线"了。
2. **手机 App、小程序不方便**：它们不像浏览器那样会自动管理 Cookie。
3. **用户多了占内存**：每个在线用户都要占一份 Session。

**JWT 的思路正好反过来：服务器什么都不存，把"你是谁"写在一张防伪的"通行证"上，交给客户端自己保管。**

```
① 浏览器 ──用户名+密码──▶ 服务器
② 服务器验证通过，生成一个 token（通行证），里面写着"我是 tom，有效期到明天"，并【签名】
③ 服务器 ──返回 token──▶ 浏览器（服务器自己不保存）
④ 之后每次请求，前端在请求头里带上：Authorization: Bearer <token>
⑤ 服务器检查签名是否正确、是否过期 → 正确就相信"这是 tom"
```

这就是所谓的**无状态（stateless）**：服务器不保存登录状态。

### ❓ 自测

1. Session 方式中，"用户已登录"这个信息存在哪里？JWT 方式中呢？
2. 用一句话说出"无状态"是什么意思。
3. 为什么说 JWT 更适合"多台服务器"的场景？

---

## 第 2 节　JWT 长什么样？

### 📖 阅读

- 阮一峰教程**第三部分「JWT 的数据结构」**
- （选读，英文）JWT 官方介绍：https://jwt.io/introduction

### 💡 要点

一个 JWT 就是一个很长的字符串，**用两个点 `.` 分成三段**：

```
eyJhbGciOiJIUzI1NiJ9 . eyJzdWIiOiJ0b20iLCJleHAiOjE3MDAwMDAwMDB9 . 4Hb3_kN2...
└──── Header ────┘   └──────────── Payload ───────────────┘   └ Signature ┘
     头部                          载荷                            签名
```

| 部分 | 内容 | 例子（解码后） |
|---|---|---|
| Header | 用的是什么签名算法 | `{"alg":"HS256"}` |
| Payload | 真正要传递的数据（叫做 claims，"声明"） | `{"sub":"tom","iat":1700000000,"exp":1700086400}` |
| Signature | 用密钥对前两部分算出来的签名，防止篡改 | 一串看不懂的字符 |

Payload 里常用的几个"标准字段"（都是 3 个字母的缩写）：

| 字段 | 全称 | 含义 | 本项目里放什么 |
|---|---|---|---|
| `sub` | subject | 主题，这个 token 是"关于谁"的 | 用户名 |
| `iat` | issued at | 签发时间 | 当前时间 |
| `exp` | expiration | 过期时间 | 当前时间 + 24 小时 |

> ⚠ **非常重要**：Header 和 Payload 只是做了 **Base64URL 编码**，**不是加密**！
> 任何人拿到 token 都能解码看到里面的内容。
> 所以：**绝对不能把密码、身份证号这类敏感信息放进 Payload。**

### 🛠 动手

1. 打开 https://jwt.io
2. 把下面这个 token 粘贴到页面上输入 JWT 的框里（解码 / Decoder 模式）：
   ```
   eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIiwibmFtZSI6IkpvaG4gRG9lIiwiaWF0IjoxNTE2MjM5MDIyfQ.SflKxwRJSMeKKF2QT4fwpMeJf36POk6yJV_adQssw5c
   ```
3. 看解码出来的 HEADER 和 PAYLOAD，找出 `sub`、`name`、`iat` 分别是什么。
4. 把 `iat` 的数字复制到搜索引擎里搜"时间戳转换"，看看这个 token 是哪天签发的。

### ❓ 自测

1. JWT 由哪三部分组成？用什么符号分隔？
2. `sub`、`iat`、`exp` 分别是什么意思？
3. 别人截获了你的 token，能看到 Payload 里的内容吗？为什么？
4. 能不能把用户的密码放进 Payload？为什么？

---

## 第 3 节　签名：为什么 token 改不了？

### 📖 阅读

- 阮一峰教程**第三部分中的「Signature」小节**

### 💡 要点

第 2 节说过，Payload 谁都能看到。那坏人能不能把 `"sub":"tom"` 改成 `"sub":"admin"`，冒充管理员？

**不能，因为有签名。** 签名是这样算出来的：

```
Signature = HMACSHA256( Header + "." + Payload ,  密钥 )
```

- **密钥（secret）只有服务器知道**，在我们项目里由配置项 `JWT_SECRET`（环境变量或本机私有的 `application-local.yml`）注入到 `JwtUtil`，不写在代码里。
- 服务器收到 token 后，会用自己的密钥把 Header + Payload **重新算一遍签名**，再和 token 里带的签名比较：
  - 一致 → 内容没被改过 ✅
  - 不一致 → 被篡改了，拒绝 ❌
- 坏人改了 Payload，就必须重新算签名，可他没有密钥，算不出正确的签名。

> 🔖 打个比方：Payload 就像一封**没封口**的信，谁都能看；
> 签名就像信封上**只有服务器才有的印章**，信的内容一被改，印章就对不上了。

### 🛠 动手

1. 还是在 https://jwt.io 上，把第 2 节的 token 粘进去。页面上有一个**签名校验（Signature / Secret）**区域，没填密钥或密钥不对时，会提示签名无效（invalid signature）。
2. 在密钥（secret）输入框里填 `your-256-bit-secret`，提示会变成签名有效（signature verified）。
3. 再随便改一个字母的密钥，看看提示是不是又变成无效了。
4. 切换到"生成（Encoder）"模式，把 Payload 里的 `"name": "John Doe"` 改成你的名字，观察生成的 token **第二段和第三段**都变了。

> 网站界面可能会改版，按钮名称不一定完全一样，找"Secret / Signature / Verify"这类字样即可。
5. 思考：如果你不知道密钥，能生成出正确的第三段吗？

（完成练习 6 之后，测试 `Ex6_JwtUtilTest.tamperedPayload` 验证的就是这件事。）

### ❓ 自测

1. 签名是用什么算出来的？（两样东西）
2. 服务器是怎样判断 token 有没有被篡改的？
3. 如果 `SECRET_KEY` 泄露了，会有什么后果？
4. "签名"和"加密"有什么区别？JWT 的 Payload 是加密的吗？

---

## 第 4 节　用 jjwt 生成和解析 token（→ 练习 6、练习 5-2）

### 📖 阅读

- jjwt 官方 README（英文，但代码一看就懂）：https://github.com/jwtk/jjwt
  重点看这几节：
  - **Quickstart**
  - **Creating a JWT**（生成）
  - **Reading a JWT**（解析）

### ⚠ 先看这个：新旧写法对照

本项目用的是 **jjwt 0.12.3**。网上（包括很多中文博客）大量教程用的是 **0.9 / 0.11 的老写法**，照抄会报错或出现删除线（表示已过时）。
**看到左边那种写法，就换成右边的：**

| 作用 | ❌ 老写法（不要用） | ✅ 0.12 新写法（用这个） |
|---|---|---|
| 设置主题 | `.setSubject(...)` | `.subject(...)` |
| 设置签发时间 | `.setIssuedAt(...)` | `.issuedAt(...)` |
| 设置过期时间 | `.setExpiration(...)` | `.expiration(...)` |
| 签名 | `.signWith(SignatureAlgorithm.HS256, "字符串")` | `.signWith(SecretKey对象)` |
| 创建解析器 | `Jwts.parser().setSigningKey(...)` | `Jwts.parser().verifyWith(...).build()` |
| 解析 | `.parseClaimsJws(token).getBody()` | `.parseSignedClaims(token).getPayload()` |

### 💡 要点

**生成 token**：就像填一张表，填完盖章（签名），最后压缩成字符串：

```
Jwts.builder()          // 拿一张空白通行证
    .subject(...)       // 写上：这是谁
    .issuedAt(...)      // 写上：什么时候发的
    .expiration(...)    // 写上：什么时候过期
    .signWith(...)      // 盖章（用密钥签名）
    .compact();         // 压成 xxx.yyy.zzz 字符串
```

**解析 token**：先告诉解析器用哪把钥匙验章，再解析：

```
Jwts.parser()                   // 拿一个验证器
    .verifyWith(...)            // 告诉它用哪个密钥验章
    .build()                    // 造好验证器
    .parseSignedClaims(token)   // 验章 + 检查过期 + 解析
    .getPayload();              // 取出 Payload（Claims 对象）
```

`parseSignedClaims` 遇到下面这些情况会**直接抛异常**：

| 情况 | 抛出的异常 | 它们的共同父类 |
|---|---|---|
| 签名不对（被篡改） | `SignatureException` | `JwtException` |
| 已经过期 | `ExpiredJwtException` | `JwtException` |
| 格式不对（乱写的字符串） | `MalformedJwtException` | `JwtException` |
| 传入 null 或空字符串 | `IllegalArgumentException` | — |

所以 `validateToken` 的思路就是：**调用一次解析，不抛异常就是合法的；抛了就返回 false。**

拿到 `Claims` 后，`claims.getSubject()` 就能取出用户名。

### 🛠 动手：完成练习 6

1. 打开 `src/main/java/org/example/util/JwtUtil.java`，按注释完成 6-1 到 6-4。
2. 运行测试 `Ex6_JwtUtilTest`（这个测试**不需要数据库**，可以最先做）。
3. 全部通过后，回到 `AuthController` 完成 **练习 5-2**：登录成功后返回 token。
4. 启动项目，用 Postman 登录，把返回的 token 粘贴到 https://jwt.io，看看 Payload 里是不是你的用户名。

### ❓ 自测

1. `generateToken` 里，用户名放在哪个字段？
2. `extractAllClaims` 遇到被篡改的 token 会怎样？
3. 为什么 `validateToken` 里要用 try-catch？如果不捕获异常，过滤器里会发生什么？
4. 网上教程里出现 `setSubject`、`parseClaimsJws` 时，你应该换成什么？

---

## 第 5 节　JWT 在 Spring Security 中的位置（→ 练习 4-2、7、8）

### 📖 阅读

- Spring Security 官方文档 · 架构（英文，看图为主）：
  https://docs.spring.io/spring-security/reference/servlet/architecture.html
  重点看：**A Review of Filters**、**SecurityFilterChain**、**Adding a Custom Filter**
- Spring Security 官方文档 · SecurityContextHolder：
  https://docs.spring.io/spring-security/reference/servlet/authentication/architecture.html#servlet-authentication-securitycontextholder
- `OncePerRequestFilter` 文档：
  https://docs.spring.io/spring-framework/docs/current/javadoc-api/org/springframework/web/filter/OncePerRequestFilter.html

### 💡 要点

#### 1）一个请求进来，会经过一串过滤器（过滤器链）

```
请求  GET /dishes
Header: Authorization: Bearer eyJhbGc...
   │
   ▼
┌─────────────────────────────────────────┐
│ ... 其他过滤器 ...                        │
├─────────────────────────────────────────┤
│ ★ JwtAuthenticationFilter（你写的）       │  ← 练习 7
│   1. 取出 token                          │
│   2. 校验 token                          │
│   3. 加载用户 → 放进 SecurityContextHolder│
├─────────────────────────────────────────┤
│ UsernamePasswordAuthenticationFilter     │  （处理表单登录，我们用不到）
├─────────────────────────────────────────┤
│ ... 其他过滤器 ...                        │
├─────────────────────────────────────────┤
│ AuthorizationFilter（检查访问规则）        │  ← 练习 4-3 配置的规则在这里生效
│   SecurityContextHolder 里有用户吗？      │
│     有  → 放行                            │
│     没有 → 401                            │
└─────────────────────────────────────────┘
   │
   ▼
 DishController.page()
```

#### 2）SecurityContextHolder：本次请求的"当前用户"

可以把它理解成一个**本次请求专用的小盒子**：

- 过滤器把"这是 tom，权限是 ROLE_ADMIN、dish:delete"放进盒子；
- 后面的 `AuthorizationFilter`、`@PreAuthorize`、Controller 都从这个盒子里取；
- **请求结束，盒子就清空了**。下一个请求要重新从 token 里解析出用户。这就是"无状态"。

练习 8 里 `getCurrentUser()` 就是从这个盒子里取用户名。

#### 3）为什么过滤器要加在 `UsernamePasswordAuthenticationFilter` 之前？（练习 7-2）

因为必须在**检查访问规则之前**，就把用户信息放进 SecurityContextHolder。
如果加得太晚，检查规则时盒子里还是空的，就会被当成"未登录"返回 401。
`addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)` 是最常见的写法。

#### 4）为什么要设置 STATELESS？（练习 4-2）

我们已经用 token 来识别用户了，不再需要 Session。
设置 `SessionCreationPolicy.STATELESS` 后，Spring Security 就不会创建 Session，也不会返回 `JSESSIONID` 这个 Cookie。

#### 5）没带 token 的请求，过滤器为什么也要放行？

过滤器只负责一件事：**"有合法 token，就告诉系统这是谁"**。
"谁能访问什么"是练习 4-3 的访问规则决定的，比如 `/auth/login` 本来就不需要 token。
所以过滤器无论如何都要 `filterChain.doFilter(...)` 放行，没登录的人会在后面的 `AuthorizationFilter` 被拦下来。

#### 6）`UsernamePasswordAuthenticationToken` 的两个构造方法

| 写法 | 含义 | 在哪里用 |
|---|---|---|
| `new UsernamePasswordAuthenticationToken(用户名, 密码)` | **待认证**：我声称我是 tom，密码是这个，请帮我验证 | 练习 5-1 登录时，交给 AuthenticationManager |
| `new UsernamePasswordAuthenticationToken(userDetails, null, 权限列表)` | **已认证**：已经确认是 tom 了，这是他的权限 | 练习 7 过滤器中，放进 SecurityContextHolder |

### 🛠 动手：完成练习 4-2、7、8

1. `SecurityConfig` 中完成 **4-2**（STATELESS）。
2. `JwtAuthenticationFilter` 中完成 **7-1**。
3. `SecurityConfig` 中完成 **7-2**（addFilterBefore）。
4. `AuthController` 中完成 **练习 8**。
5. 运行 `Ex7_JwtFilterTest`、`Ex8_CurrentUserTest`。
6. 用 Postman 实际走一遍完整流程（见 README 的「Postman 手动测试」）。

### ❓ 自测

1. 请求到达 Controller 之前，JWT 过滤器做了哪几件事？
2. 如果过滤器忘了调用 `filterChain.doFilter(...)`，会发生什么？
3. 为什么 JWT 过滤器必须在"检查访问规则"之前执行？
4. 不带 token 访问 `/dishes`，是哪一步返回了 401？
5. 为什么要把 `userDetails.getAuthorities()` 传进 Authentication？不传的话，删除菜品会返回什么？

---

## 第 6 节　JWT 的缺点和安全注意事项

### 📖 阅读

- 阮一峰教程**第五部分「JWT 的几个特点」**
- （选读，英文）OWASP JWT 安全清单：
  https://cheatsheetseries.owasp.org/cheatsheets/JSON_Web_Token_for_Java_Cheat_Sheet.html

### 💡 要点

| 注意事项 | 说明 |
|---|---|
| **token 发出去就收不回来** | 服务器不保存 token，所以在它过期之前一直有效。"登出"只能让前端删掉 token；如果 token 被偷了，服务器没办法让它马上失效（除非另外做"黑名单"）。 |
| **有效期不要太长** | 正因为收不回来，有效期越短越安全。真实项目常用"短期 access token + 长期 refresh token"。 |
| **Payload 不放敏感信息** | 它只是 Base64 编码，谁都能解码看到。 |
| **密钥要保密、要够长** | 不能写死在代码里提交到 Git，一般放在配置文件或环境变量中。HS256 要求密钥至少 32 字节。 |
| **必须用 HTTPS** | 否则 token 在网络上传输时可能被别人截获，冒充你登录。 |

### ❓ 思考题（写在笔记本上）

1. 用户点了"退出登录"，但他的 token 之前被别人复制走了，别人还能用吗？怎么改进？
2. 以前项目里的签名密钥直接写在 `JwtUtil.java` 中并提交到了仓库，这样做有什么问题？现在改成从 `JWT_SECRET` 配置读取，为什么更安全？
3. 用户修改了密码，旧的 token 还有效吗？这合理吗？
4. Session 和 JWT 各有什么优缺点？你觉得什么场景用 Session 更好？

---

## 附：阅读资料汇总

| 资料 | 语言 | 用在哪 |
|---|---|---|
| [阮一峰《JSON Web Token 入门教程》](https://www.ruanyifeng.com/blog/2018/07/json_web_token-tutorial.html) | 中文 | 第 1、2、3、6 节，**必读** |
| [jwt.io 在线解析工具](https://jwt.io) | — | 第 2、3、4 节动手 |
| [JWT 官方介绍](https://jwt.io/introduction) | 英文 | 第 2 节选读 |
| [jjwt 官方 README](https://github.com/jwtk/jjwt) | 英文 | 第 4 节，写代码时查 API |
| [Spring Security 架构文档](https://docs.spring.io/spring-security/reference/servlet/architecture.html) | 英文 | 第 5 节 |
| [SecurityContextHolder 文档](https://docs.spring.io/spring-security/reference/servlet/authentication/architecture.html#servlet-authentication-securitycontextholder) | 英文 | 第 5 节 |
| [OWASP JWT 安全清单](https://cheatsheetseries.owasp.org/cheatsheets/JSON_Web_Token_for_Java_Cheat_Sheet.html) | 英文 | 第 6 节选读 |
| [RFC 7519（JWT 标准原文）](https://datatracker.ietf.org/doc/html/rfc7519) | 英文 | 想深入了解再看 |

> 💡 英文文档看不懂？可以用浏览器自带的"翻译成中文"功能，或者把段落复制到翻译工具里。
> 但**代码部分不要翻译**，直接看原文。
