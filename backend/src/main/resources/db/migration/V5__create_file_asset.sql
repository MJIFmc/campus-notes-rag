-- 文件作用：创建课程资料的文件元数据表。
-- 所属层次：数据库迁移脚本（Flyway V5）
-- 代码逻辑：
-- 1. 建表 file_asset，只存文件元信息，文件实体存放在磁盘（默认 backend/uploads/ 下的用户子目录）。
-- 2. stored_name 是 UUID 重命名后的落盘文件名并建唯一索引，original_name 保留用户原始文件名用于下载时展示。
-- 3. 记录 content_type 与 size_bytes，下载时据此设置响应头与内容长度。
-- 4. (user_id, created_at) 索引支持按用户列出资料并按上传时间倒序。
CREATE TABLE `file_asset` (
  `file_id`       BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`       BIGINT       NOT NULL,
  `original_name` VARCHAR(255) NOT NULL,
  `stored_name`   VARCHAR(100) NOT NULL,
  `content_type`  VARCHAR(255) NOT NULL,
  `size_bytes`    BIGINT       NOT NULL,
  `created_at`    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`file_id`),
  UNIQUE KEY `uk_file_asset_stored_name` (`stored_name`),
  KEY `idx_file_asset_user_created` (`user_id`, `created_at`),
  CONSTRAINT `fk_file_asset_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
