-- ---------------------------------------------------------------------------
-- 已有数据库升级脚本：食堂点单 → 外卖点单（角色/账号改名 + 订单增加配送地址）
-- 适用于在本次改动之前已经建过库的电脑。新环境直接按 README 重建库即可，不需要执行。
-- 用法（注意必须带 --default-character-set=utf8mb4，否则中文会乱码）：
--   mysql -uroot -p --default-character-set=utf8mb4 springtest < docs/sql/upgrade-to-delivery.sql
-- 建议先执行本脚本，再启动新版后端；如果后端已经先启动过，本脚本也会把账号角色修正过来。
-- ---------------------------------------------------------------------------

-- 1. 订单表增加配送地址（如果这一行报“列已存在”，说明已执行过，可跳过）
ALTER TABLE orders ADD COLUMN address VARCHAR(200) NULL COMMENT '配送地址（下单必填，由接口校验）' AFTER remark;

-- 2. 角色与权限改名
UPDATE roles SET code = 'MERCHANT', name = '商家', description = '接单、送达、驳回' WHERE code = 'CANTEEN';
UPDATE roles SET name = '顾客', description = '点单、填写配送地址、查看与取消自己的订单' WHERE code = 'CUSTOMER';
UPDATE permissions SET name = '确认送达' WHERE code = 'order:complete';

-- 3. 演示账号改名；如果新版后端已经先启动并自动建好了 merchant，就删掉旧的 canteen
UPDATE users SET nickname = '顾客小张' WHERE username = 'customer';
DELETE ur FROM user_roles ur JOIN users u ON u.id = ur.user_id WHERE u.username = 'canteen';
DELETE c FROM users c JOIN users m ON m.username = 'merchant' WHERE c.username = 'canteen';
UPDATE users SET username = 'merchant', nickname = '商家店长' WHERE username = 'canteen';

-- 4. 保证 merchant 账号拥有商家角色
DELETE ur FROM user_roles ur JOIN users u ON u.id = ur.user_id WHERE u.username = 'merchant';
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id FROM users u, roles r WHERE u.username = 'merchant' AND r.code = 'MERCHANT';
