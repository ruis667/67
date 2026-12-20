-- 已有数据库升级脚本：新增「管理员删除已结束订单」功能
-- 适用于在本功能上线之前就已经建好库的情况。全新建库（执行 schema.sql + data.sql）不需要执行本脚本。
-- 执行方式：mysql -uroot -p springtest < docs/sql/upgrade-order-delete.sql
-- 可以重复执行，不会产生重复数据。

-- 1. 新增权限
INSERT INTO permissions (code, name) SELECT 'order:delete', '删除已结束的订单'
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'order:delete');

-- 2. 授权给管理员角色（只有管理员可以删除订单）
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'ADMIN' AND p.code = 'order:delete';
