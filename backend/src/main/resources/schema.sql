-- 外卖点单系统 · 建表脚本
-- 用法：mysql -uroot -p springtest < schema.sql && mysql -uroot -p springtest < data.sql
-- 注意：会重建全部表（课程作业，重跑即回到干净状态）

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS order_message_reads;
DROP TABLE IF EXISTS order_messages;
DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS dishes;
DROP TABLE IF EXISTS announcements;
DROP TABLE IF EXISTS role_permissions;
DROP TABLE IF EXISTS user_roles;
DROP TABLE IF EXISTS permissions;
DROP TABLE IF EXISTS roles;
DROP TABLE IF EXISTS users;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------- 用户（RBAC 表 1/5） ----------
CREATE TABLE users (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(50)  NOT NULL UNIQUE,
    password   VARCHAR(255) NOT NULL COMMENT 'BCrypt 密文',
    nickname   VARCHAR(50),
    enabled    TINYINT(1)   NOT NULL DEFAULT 1 COMMENT '1 启用 / 0 禁用',
    created_at TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------- 角色（RBAC 表 2/5） ----------
CREATE TABLE roles (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    code        VARCHAR(30)  NOT NULL UNIQUE COMMENT 'ADMIN / MERCHANT / CUSTOMER / RIDER',
    name        VARCHAR(50)  NOT NULL,
    description VARCHAR(255),
    created_at  TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------- 权限（RBAC 表 3/5） ----------
CREATE TABLE permissions (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    code       VARCHAR(50)  NOT NULL UNIQUE COMMENT '如 order:create',
    name       VARCHAR(100) NOT NULL,
    created_at TIMESTAMP    DEFAULT CURRENT_TIMESTAMP
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------- 用户-角色（RBAC 表 4/5，支持一人多角色） ----------
CREATE TABLE user_roles (
    user_id INT NOT NULL,
    role_id INT NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT fk_ur_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_ur_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------- 角色-权限（RBAC 表 5/5） ----------
CREATE TABLE role_permissions (
    role_id       INT NOT NULL,
    permission_id INT NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE CASCADE,
    CONSTRAINT fk_rp_perm FOREIGN KEY (permission_id) REFERENCES permissions (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------- 业务表 1：菜品 ----------
CREATE TABLE dishes (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100)   NOT NULL,
    category    VARCHAR(50)    NOT NULL,
    price       DECIMAL(10, 2) NOT NULL,
    description VARCHAR(255),
    status      VARCHAR(20)    NOT NULL DEFAULT 'ON_SALE' COMMENT 'ON_SALE / OFF_SALE',
    stock       INT            NOT NULL DEFAULT -1 COMMENT '剩余份数；-1 表示不限量，0 表示已售罄',
    created_at  TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_dishes_name (name),
    INDEX idx_dishes_category (category)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------- 业务表 2：订单 ----------
CREATE TABLE orders (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    order_no      VARCHAR(32)    NOT NULL UNIQUE,
    user_id       INT            NOT NULL,
    status        VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    total_amount  DECIMAL(10, 2) NOT NULL DEFAULT 0,
    remark        VARCHAR(255),
    address       VARCHAR(200)   COMMENT '配送地址（下单必填，由接口校验）',
    reject_reason VARCHAR(255),
    rider_id     INT            COMMENT '接这单配送的外卖员，未接单为空',
    created_at    TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT fk_orders_rider FOREIGN KEY (rider_id) REFERENCES users (id) ON DELETE SET NULL,
    INDEX idx_orders_user (user_id),
    INDEX idx_orders_status (status),
    INDEX idx_orders_rider (rider_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------- 订单明细（订单 1 : N 明细） ----------
CREATE TABLE order_items (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    order_id  INT            NOT NULL,
    dish_id   INT            NOT NULL,
    dish_name VARCHAR(100)   NOT NULL COMMENT '下单时快照',
    price     DECIMAL(10, 2) NOT NULL COMMENT '下单时快照',
    quantity  INT            NOT NULL,
    CONSTRAINT fk_items_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    INDEX idx_items_order (order_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------- 订单留言（顾客 / 商家 / 外卖员围绕一笔订单的客服沟通） ----------
CREATE TABLE order_messages (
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

-- ---------- 留言已读位置（每人每笔订单一条：我已经读到第几条） ----------
CREATE TABLE order_message_reads (
    order_id     INT NOT NULL,
    user_id      INT NOT NULL,
    last_read_id INT NOT NULL DEFAULT 0 COMMENT '该用户在这笔订单里最后读到的留言 id',
    PRIMARY KEY (order_id, user_id),
    CONSTRAINT fk_read_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- ---------- 业务表 3：公告 ----------
CREATE TABLE announcements (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    title        VARCHAR(100) NOT NULL,
    content      VARCHAR(500) NOT NULL,
    publisher_id INT          NOT NULL,
    status       VARCHAR(20)  NOT NULL DEFAULT 'PUBLISHED' COMMENT 'PUBLISHED / HIDDEN',
    created_at   TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP    DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_ann_user FOREIGN KEY (publisher_id) REFERENCES users (id),
    INDEX idx_ann_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;
