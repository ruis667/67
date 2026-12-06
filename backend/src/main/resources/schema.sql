-- 创建用户表
CREATE TABLE IF NOT EXISTS users (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 创建图书表（如果你的数据库里已经有 books 表，这句不会覆盖它）
CREATE TABLE IF NOT EXISTS books (
    id INT PRIMARY KEY,
    type VARCHAR(50),
    name VARCHAR(100),
    description VARCHAR(255)
);
