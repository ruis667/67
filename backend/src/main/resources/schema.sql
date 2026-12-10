-- 食堂点单系统 · 数据库结构
-- 在 springtest 库里执行：mysql -uroot -p springtest < schema.sql
-- 注意：本脚本会重建这四张表（课程作业用，重跑即可回到干净状态）

DROP TABLE IF EXISTS order_items;
DROP TABLE IF EXISTS orders;
DROP TABLE IF EXISTS dishes;
DROP TABLE IF EXISTS users;

-- 用户表：role 决定 RBAC 角色（CUSTOMER 学生 / CANTEEN 食堂员工 / ADMIN 管理员）
CREATE TABLE users (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    username   VARCHAR(50)  NOT NULL UNIQUE,
    password   VARCHAR(255) NOT NULL,          -- BCrypt 密文
    nickname   VARCHAR(50),
    role       VARCHAR(20)  NOT NULL DEFAULT 'CUSTOMER',
    created_at TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_users_role (role)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 菜品表
CREATE TABLE dishes (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(100)   NOT NULL,
    category    VARCHAR(50)    NOT NULL,
    price       DECIMAL(10, 2) NOT NULL,
    description VARCHAR(255),
    status      VARCHAR(20)    NOT NULL DEFAULT 'ON_SALE',   -- ON_SALE / OFF_SALE
    created_at  TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_dishes_name (name),
    INDEX idx_dishes_category (category)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 订单表：status 是状态机的当前状态
CREATE TABLE orders (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    order_no      VARCHAR(32)    NOT NULL UNIQUE,
    user_id       INT            NOT NULL,
    status        VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    total_amount  DECIMAL(10, 2) NOT NULL DEFAULT 0,
    remark        VARCHAR(255),
    reject_reason VARCHAR(255),
    created_at    TIMESTAMP      DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP      DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_orders_user FOREIGN KEY (user_id) REFERENCES users (id),
    INDEX idx_orders_user (user_id),
    INDEX idx_orders_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 订单明细表（下单时把菜名和单价快照下来，菜品改价不影响历史订单）
CREATE TABLE order_items (
    id        INT AUTO_INCREMENT PRIMARY KEY,
    order_id  INT            NOT NULL,
    dish_id   INT            NOT NULL,
    dish_name VARCHAR(100)   NOT NULL,
    price     DECIMAL(10, 2) NOT NULL,
    quantity  INT            NOT NULL,
    CONSTRAINT fk_items_order FOREIGN KEY (order_id) REFERENCES orders (id) ON DELETE CASCADE,
    INDEX idx_items_order (order_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4;

-- 演示用菜品（价格单位：元）
INSERT INTO dishes (name, category, price, description, status) VALUES
('红烧肉',   '荤菜', 15.00, '肥而不腻，食堂招牌', 'ON_SALE'),
('宫保鸡丁', '荤菜', 12.00, '微辣，花生米管够',   'ON_SALE'),
('清炒时蔬', '素菜',  6.00, '当季青菜',           'ON_SALE'),
('番茄炒蛋', '素菜',  8.00, '国民下饭菜',         'ON_SALE'),
('紫菜蛋花汤', '汤品', 3.00, '送饭神器',          'ON_SALE'),
('米饭',     '主食',  1.50, '一碗',               'ON_SALE'),
('冰镇酸梅汤', '饮品', 4.00, '夏天限定',          'OFF_SALE');

-- 演示账号（admin / canteen / customer，密码 123456）不在这里写死：
-- BCrypt 带随机盐，密文没法手写；应用启动时由 DemoDataSeeder 用 PasswordEncoder 生成并插入。

