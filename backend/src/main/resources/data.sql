-- 食堂点单系统 · 种子数据
-- 用法：mysql -uroot -p springtest < data.sql（在 schema.sql 之后执行）
-- 演示账号（密码均为 123456）由应用启动时 DemoDataSeeder 用 BCrypt 生成，见 README

-- ---------- 角色 ----------
INSERT INTO roles (code, name, description) VALUES
('ADMIN',    '管理员',   '系统管理员：菜品/公告/用户/角色管理 + 订单管理'),
('CANTEEN',  '食堂员工', '接单、出餐、驳回'),
('CUSTOMER', '学生',     '点餐、查看与取消自己的订单');

-- ---------- 权限 ----------
INSERT INTO permissions (code, name) VALUES
('dish:read',      '查看菜品'),
('dish:create',    '新增菜品'),
('dish:update',    '修改菜品'),
('dish:delete',    '删除菜品'),
('order:create',   '下单'),
('order:read:self','查看自己的订单'),
('order:read:all', '查看全部订单'),
('order:accept',   '接单'),
('order:complete', '出餐完成'),
('order:reject',   '驳回订单'),
('order:cancel',   '取消自己的订单'),
('announcement:read',   '查看公告'),
('announcement:manage', '发布/修改/删除公告'),
('user:read',      '查看用户'),
('user:manage',    '新增/修改/删除/禁用用户'),
('user:role',      '分配用户角色'),
('role:read',      '查看角色'),
('role:manage',    '新增/修改/删除角色及分配权限');

-- ---------- 角色 × 权限 ----------
-- 管理员：全部权限
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.code = 'ADMIN';

-- 食堂员工
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'CANTEEN'
  AND p.code IN ('dish:read','order:read:all','order:accept','order:complete','order:reject','announcement:read');

-- 学生
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'CUSTOMER'
  AND p.code IN ('dish:read','order:create','order:read:self','order:cancel','announcement:read');

-- ---------- 菜品 ----------
INSERT INTO dishes (name, category, price, description, status) VALUES
('红烧肉',     '荤菜', 15.00, '肥而不腻，食堂招牌', 'ON_SALE'),
('宫保鸡丁',   '荤菜', 12.00, '微辣，花生米管够',   'ON_SALE'),
('清炒时蔬',   '素菜',  6.00, '当季青菜',           'ON_SALE'),
('番茄炒蛋',   '素菜',  8.00, '国民下饭菜',         'ON_SALE'),
('紫菜蛋花汤', '汤品',  3.00, '送饭神器',           'ON_SALE'),
('米饭',       '主食',  1.50, '一碗',               'ON_SALE'),
('冰镇酸梅汤', '饮品',  4.00, '夏天限定',           'OFF_SALE');
