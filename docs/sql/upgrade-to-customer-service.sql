-- ---------------------------------------------------------------------------
-- 已有数据库升级脚本：增加「订单留言（客服）」
-- 适用于在本次改动之前已经建过库的电脑。新环境直接按 README 重建库即可，不需要执行。
-- 用法（注意必须带 --default-character-set=utf8mb4，否则中文会乱码）：
--   mysql -uroot -p --default-character-set=utf8mb4 springtest < docs/sql/upgrade-to-customer-service.sql
-- 本脚本可以重复执行。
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

-- 2. 新权限：查看 / 发送订单留言
INSERT INTO permissions (code, name)
SELECT 'message:read', '查看订单留言'
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'message:read');
INSERT INTO permissions (code, name)
SELECT 'message:send', '发送订单留言'
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'message:send');

-- 3. 顾客与商家都获得留言权限（管理员拥有全部权限，见下）
INSERT IGNORE INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r CROSS JOIN permissions p
WHERE r.code IN ('ADMIN', 'MERCHANT', 'CUSTOMER')
  AND p.code IN ('message:read', 'message:send');
