-- 创建单元测试专用的数据库（只需执行一次）
--
-- 用法：
--   mysql -uroot -p < docs/sql/create-test-db.sql
--
-- 说明：
--   1. 后端测试（mvn test）连的是这个独立的库，不会动演示库 springtest。
--   2. 库里只需要是空的：每次运行 mvn test 都会自动重建全部表并灌入种子数据。
--   3. MySQL 5.7 和 8.0 都可以使用这条语句。
CREATE DATABASE IF NOT EXISTS springtest_test DEFAULT CHARACTER SET utf8mb4;
