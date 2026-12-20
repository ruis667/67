-- ---------------------------------------------------------------------------
-- 已有数据库升级脚本：增加「订单留言（客服）」+「外卖员角色」
-- 适用于在本次改动之前已经建过库的电脑。新环境直接按 README 重建库即可，不需要执行。
-- 用法（注意必须带 --default-character-set=utf8mb4，否则中文会乱码）：
--   mysql -uroot -p --default-character-set=utf8mb4 springtest < docs/sql/upgrade-to-customer-service.sql
-- 本脚本可以重复执行。请先执行本脚本，再启动新版后端。
-- ---------------------------------------------------------------------------

-- 1. 留言表 + 已读位置表
CREATE TABLE IF NOT EXISTS order_messages (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    order_id    INT           NOT NULL,
    sender_id   INT           NOT NULL COMMENT '发消息的用户',
    sender_name VARCHAR(50)   NOT NULL COMMENT '发消息时的昵称快照',
    sender_role VARCHAR(20)   NOT NULL COMMENT '发消息时的角色：CUSTOMER / MERCHANT / RIDER / ADMIN / SYSTEM',
    content     VARCHAR(500)  NOT NULL,
    created_at  TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_msg_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    INDEX idx_msg_order (order_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

CREATE TABLE IF NOT EXISTS order_message_reads (
    order_id     INT NOT NULL,
    user_id      INT NOT NULL,
    last_read_id INT NOT NULL DEFAULT 0 COMMENT '该用户在这笔订单里最后读到的留言 id',
    PRIMARY KEY (order_id, user_id),
    CONSTRAINT fk_read_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 2. 订单表增加外卖员列（已存在则跳过）
SET @sql = (SELECT IF(
    (SELECT COUNT(*) FROM information_schema.COLUMNS
      WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND COLUMN_NAME = 'rider_id') = 0,
    'ALTER TABLE orders ADD COLUMN rider_id INT NULL COMMENT ''接这单配送的外卖员，未接单为空'' AFTER reject_reason',
    'SELECT ''rider_id 已存在，跳过'''));
PREPARE s FROM @sql;
EXECUTE s;
DEALLOCATE PREPARE s;

SET @sql = (SELECT IF(
    (SELECT COUNT(*) FROM information_schema.STATISTICS
      WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'orders' AND INDEX_NAME = 'idx_orders_rider') = 0,
    'ALTER TABLE orders ADD INDEX idx_orders_rider (rider_id)',
    'SELECT ''idx_orders_rider 已存在，跳过'''));
PREPARE s FROM @sql;
EXECUTE s;
DEALLOCATE PREPARE s;

-- 3. 新角色与权限
INSERT INTO roles (code, name, description)
SELECT 'RIDER', '外卖员', '接配送单、确认送达、在订单下与顾客和商家沟通'
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE code = 'RIDER');

INSERT INTO permissions (code, name) SELECT 'message:read', '查看订单留言'
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'message:read');
INSERT INTO permissions (code, name) SELECT 'message:send', '发送订单留言'
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'message:send');
INSERT INTO permissions (code, name) SELECT 'order:read:deliver', '查看待配送订单'
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'order:read:deliver');
INSERT INTO permissions (code, name) SELECT 'order:grab', '接配送单'
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'order:grab');
INSERT INTO permissions (code, name) SELECT 'order:deliver', '外卖员确认送达'
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'order:deliver');

-- 4. 角色 × 权限：管理员拥有全部权限；商家/顾客可留言；外卖员接单配送 + 留言
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.code = 'ADMIN';

INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'RIDER'
  AND p.code IN ('order:read:deliver','order:grab','order:deliver','announcement:read',
                 'message:read','message:send');

-- 5. 演示账号 rider（密码 abc123）会在新版后端启动时自动创建，这里不用手动加。
--    如果后端先于本脚本启动过，重启一次后端即可补建。
