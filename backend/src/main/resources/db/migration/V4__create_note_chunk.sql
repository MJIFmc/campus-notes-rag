CREATE TABLE `note_chunk` (
  `chunk_id`        BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`         BIGINT       NOT NULL,
  `note_id`         BIGINT       NOT NULL,
  `chunk_index`     INT          NOT NULL,
  `heading`         TEXT         NULL,
  `content`         LONGTEXT     NOT NULL,
  `embedding`       LONGTEXT     NOT NULL,
  `embedding_model` VARCHAR(100) NOT NULL,
  `embedding_dim`   INT          NOT NULL,
  `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`chunk_id`),
  UNIQUE KEY `uk_note_chunk_note_index` (`note_id`, `chunk_index`),
  KEY `idx_note_chunk_user` (`user_id`),
  KEY `idx_note_chunk_note` (`note_id`),
  CONSTRAINT `fk_note_chunk_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`),
  CONSTRAINT `fk_note_chunk_note` FOREIGN KEY (`note_id`) REFERENCES `note` (`note_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
