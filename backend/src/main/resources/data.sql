-- 外卖点单系统 · 种子数据（可重复执行：全部使用 INSERT IGNORE）
-- 用法：mysql -uroot -p springtest < data.sql（在 schema.sql 之后执行）
-- 演示账号（密码 abc123）由应用启动时 DemoDataSeeder 用 BCrypt 生成，见 README

-- ---------- 角色 ----------
INSERT IGNORE INTO roles (code, name, description) VALUES
('ADMIN',    '管理员',   '系统管理员：菜品/公告/用户/角色管理 + 订单管理'),
('MERCHANT',  '商家', '接单、送达、驳回'),
('CUSTOMER', '顾客',     '点单、查看与取消自己的订单'),
('RIDER',    '外卖员',   '接配送单、确认送达、在订单下与顾客和商家沟通');

-- ---------- 权限 ----------
INSERT IGNORE INTO permissions (code, name) VALUES
('dish:read',      '查看菜品'),
('dish:create',    '新增菜品'),
('dish:update',    '修改菜品'),
('dish:delete',    '删除菜品'),
('order:create',   '下单'),
('order:read:self','查看自己的订单'),
('order:read:all', '查看全部订单'),
('order:accept',   '接单'),
('order:complete', '确认送达'),
('order:reject',   '驳回订单'),
('order:cancel',   '取消自己的订单'),
('order:delete',   '删除已结束的订单'),
('order:read:deliver', '查看待配送订单'),
('order:grab',    '接配送单'),
('order:deliver', '外卖员确认送达'),
('message:read',   '查看订单留言'),
('message:send',   '发送订单留言'),
('announcement:read',   '查看公告'),
('announcement:manage', '发布/修改/删除公告'),
('user:read',      '查看用户'),
('user:manage',    '新增/修改/删除/禁用用户'),
('user:role',      '分配用户角色'),
('role:read',      '查看角色'),
('role:manage',    '新增/修改/删除角色及分配权限');

-- ---------- 角色 × 权限 ----------
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p WHERE r.code = 'ADMIN';

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'MERCHANT'
  AND p.code IN ('dish:read','order:read:all','order:accept','order:complete','order:reject','announcement:read',
                 'message:read','message:send');

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'CUSTOMER'
  AND p.code IN ('dish:read','order:create','order:read:self','order:cancel','announcement:read',
                 'message:read','message:send');

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'RIDER'
  AND p.code IN ('order:read:deliver','order:grab','order:deliver','announcement:read',
                 'message:read','message:send');

-- ---------- 菜品（一个像样的商家菜单；stock = 剩余份数，-1 表示不限量） ----------
INSERT IGNORE INTO dishes (name, category, price, description, status, stock) VALUES
('红烧肉',       '荤菜', 15.00, '慢炖两小时，肥而不腻',       'ON_SALE', 50),
('宫保鸡丁',     '荤菜', 13.00, '鸡腿肉丁配花生，微辣',       'ON_SALE', 50),
('糖醋里脊',     '荤菜', 14.00, '外酥里嫩，酸甜开胃',         'ON_SALE', 50),
('土豆烧牛肉',   '荤菜', 18.00, '牛腩炖土豆，拌饭一绝',       'ON_SALE', 50),
('可乐鸡翅',     '荤菜', 12.00, '六个一份，甜咸口',           'ON_SALE', 50),
('鱼香肉丝',     '荤菜', 13.00, '没有鱼的鱼香味',             'ON_SALE', 50),
('番茄炒蛋',     '素菜',  8.00, '国民下饭菜',                 'ON_SALE', 60),
('清炒时蔬',     '素菜',  6.00, '当天现摘青菜',               'ON_SALE', 60),
('麻婆豆腐',     '素菜',  9.00, '嫩豆腐配牛肉末，微辣',       'ON_SALE', 60),
('干煸豆角',     '素菜',  9.00, '干香有嚼劲',                 'ON_SALE', 60),
('手撕包菜',     '素菜',  7.00, '大火爆炒，锅气足',           'ON_SALE', 60),
('紫菜蛋花汤',   '汤品',  3.00, '送饭神器',                   'ON_SALE', 40),
('冬瓜排骨汤',   '汤品',  6.00, '清淡解腻',                   'ON_SALE', 40),
('米饭',         '主食',  1.50, '东北大米，一碗',             'ON_SALE', -1),
('手工馒头',     '主食',  1.00, '现蒸，一个',                 'ON_SALE', -1),
('牛肉面',       '主食', 12.00, '清汤牛肉面，加蛋另算',       'ON_SALE', 30),
('冰镇酸梅汤',   '饮品',  4.00, '夏天限定，售完为止',         'OFF_SALE', 20);
