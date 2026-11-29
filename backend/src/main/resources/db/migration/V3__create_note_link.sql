CREATE TABLE `note_link` (
  `link_id`        BIGINT    NOT NULL AUTO_INCREMENT,
  `user_id`        BIGINT    NOT NULL,
  `source_note_id` BIGINT    NOT NULL,
  `target_note_id` BIGINT    NOT NULL,
  `created_at`     DATETIME  NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`link_id`),
  UNIQUE KEY `uk_note_link_source_target` (`source_note_id`, `target_note_id`),
  KEY `idx_note_link_user` (`user_id`),
  KEY `idx_note_link_target` (`target_note_id`),
  CONSTRAINT `fk_note_link_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`),
  CONSTRAINT `fk_note_link_source` FOREIGN KEY (`source_note_id`) REFERENCES `note` (`note_id`),
  CONSTRAINT `fk_note_link_target` FOREIGN KEY (`target_note_id`) REFERENCES `note` (`note_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
