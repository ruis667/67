# 图书管理系统 · 前端（Vue 3 + Element Plus + JWT）

对应后端：`../backend`（Spring Boot 3 + Spring Security + JWT）。

## 技术栈

- Vue 3（Composition API，`<script setup>`）
- Element Plus
- Axios
- Vite

## 认证方式（v1 已从 Session 改为 JWT）

```
登录  →  POST /restCase2/auth/login  →  拿到 { token }
        ↓  localStorage.setItem('book_token', token)
每次请求 → axios 请求拦截器自动加 Authorization: Bearer <token>
401   →  响应拦截器清掉 token，并派发 session-cleared 事件 → 回到登录页
刷新页面 → 用 /auth/current 验证 token 是否还有效
退出   →  调 /auth/logout（后端只回一句），客户端删除 token
```

## 项目结构

```
src/
├── api/
│   ├── http.js        # axios 实例：baseURL + JWT 请求/响应拦截器
│   ├── auth.js        # 登录 / 注册 / 登出 / 当前用户 / token 存取
│   └── books.js       # 图书增删改查、模糊搜索
├── components/
│   ├── Login.vue
│   └── Register.vue
├── App.vue            # 主界面（登录态判断 + 图书表格 + 弹窗）
├── main.js
└── style.css
```

## 安装运行

```bash
npm install
npm run dev      # http://localhost:3000
npm run build    # 生产构建，输出 dist/
```

Vite 已配置代理：`/restCase2` → `http://localhost:8080`，所以开发时不需要处理跨域。

## 后端接口约定

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | `/restCase2/auth/register` | `{username,password,email}` |
| POST | `/restCase2/auth/login` | `{username,password}` → `{success,message,username,token}` |
| POST | `/restCase2/auth/logout` | 需要 token |
| GET | `/restCase2/auth/current` | 需要 token → `{success,username,authenticated}` |
| GET | `/restCase2/books` | 需要 token |
| GET | `/restCase2/books/name?name=xx` | 需要 token，模糊搜索 |
| POST | `/restCase2/books` | 需要 token **且** `ROLE_ADMIN`（普通用户 403） |
| PUT | `/restCase2/books/{id}` | 需要 token |
| DELETE | `/restCase2/books/{id}` | 需要 token **且** `book:delete` |

## 已知限制（v2 处理）

1. 普通用户没有 `ROLE_ADMIN`，「新建」会 403 —— 等 v2 增加管理员角色。
2. 分页控件只显示总数，未真正切片。
3. 搜索未做防抖。
