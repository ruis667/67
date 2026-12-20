# frontend · 外卖点单系统（Vue 3 + Element Plus）

完整说明见仓库根目录的 [README](../README.md)。

## 运行

```bash
npm install
npm run dev      # http://localhost:3000（已代理 /restCase2 → localhost:8080）
npm run build    # 生产构建
```

后端端口不是 8080 时：

```bash
VITE_API_TARGET=http://localhost:8081 npm run dev
```

## 结构

```
src/
├── api/
│   ├── http.js       # axios 实例：自动带 Authorization、401 自动回登录页
│   ├── auth.js       # 登录 / 注册 / 退出 / 当前用户
│   └── merchant.js    # 菜品、订单、留言、用户、角色、公告接口
├── components/
│   ├── Login.vue / Register.vue
│   ├── MenuView.vue    # 点单（搜索 + 分页 + 购物车）
│   ├── MyOrders.vue    # 我的订单（筛选、取消）
│   ├── OrderManage.vue # 订单管理（接单 / 送达 / 驳回）
│   ├── DishManage.vue  # 菜品管理（增删改、上下架）
│   ├── UserManage.vue  # 用户管理（改角色，即时生效）
│   ├── RoleManage.vue  # 角色与权限管理
│   ├── AnnouncementView.vue # 公告
│   ├── RiderView.vue   # 外卖员配送工作台
│   └── OrderChat.vue   # 订单留言
├── constants.js      # 订单状态、角色文案
└── App.vue           # 登录态 + 按权限渲染标签页
```

## 权限驱动 UI

`App.vue` 根据登录返回的 `permissions` 决定显示哪些标签页，例如：

- `order:read:self` → 显示「我的订单」
- `order:read:all` → 显示「订单管理」
- `dish:create` → 显示「菜品管理」
- `user:read` → 显示「用户管理」

前端隐藏只是体验，**真正的拦截在后端**（403）。
