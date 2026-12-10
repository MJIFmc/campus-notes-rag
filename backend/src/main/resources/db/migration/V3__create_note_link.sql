-- 文件作用：创建双链关系表，记录笔记之间由 [[标题]] 语法产生的引用。
-- 所属层次：数据库迁移脚本（Flyway V3）
-- 代码逻辑：
-- 1. 建表 note_link，一行表示「源笔记 → 目标笔记」的一条有向边，是反链展示与知识图谱的数据来源。
-- 2. (source_note_id, target_note_id) 建唯一索引，避免同一篇笔记重复插入指向同一目标的链接。
-- 3. 分别为 user_id 与 target_note_id 建索引，前者支持按用户隔离查询，后者支持反链（谁引用了我）查询。
-- 4. 外键同时约束源笔记与目标笔记，因此删除笔记前必须先清理以它为端点的边。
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
