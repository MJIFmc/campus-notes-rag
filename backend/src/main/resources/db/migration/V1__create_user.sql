-- 文件作用：创建用户表，存放注册账号、密码哈希与角色。
-- 所属层次：数据库迁移脚本（Flyway V1，首个迁移）
-- 代码逻辑：
-- 1. 建表 `user`，主键 user_id 自增，username 上建唯一索引 uk_user_username 保证账号不重复。
-- 2. 只存 password_hash（BCrypt 摘要），不存明文密码；role 默认 STUDENT。
-- 3. created_at / updated_at 交由数据库自动维护，字符集 utf8mb4 与其余表保持一致。
CREATE TABLE `user` (
  `user_id`       BIGINT       NOT NULL AUTO_INCREMENT,
  `username`      VARCHAR(50)  NOT NULL,
  `password_hash` VARCHAR(255) NOT NULL,
  `role`          VARCHAR(20)  NOT NULL DEFAULT 'STUDENT',
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`user_id`),
  UNIQUE KEY `uk_user_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
