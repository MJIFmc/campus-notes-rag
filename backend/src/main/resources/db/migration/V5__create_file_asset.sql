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
