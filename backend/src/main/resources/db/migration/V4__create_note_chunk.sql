-- 文件作用：创建笔记分块表，存放按标题切分后的 Markdown 片段及其向量表示。
-- 所属层次：数据库迁移脚本（Flyway V4）
-- 代码逻辑：
-- 1. 建表 note_chunk，一行对应笔记切块后的一个片段，chunk_index 记录该块在笔记中的先后次序。
-- 2. heading 保存切块时的标题路径（如「第二章 > 2.1 线性表」），语义检索结果据此展示章节出处。
-- 3. embedding 以 JSON 文本保存 float 数组，同时记录 embedding_model 与 embedding_dim，
--    便于识别向量由哪个模型、多少维度生成，换模型时可据此判断是否需要重建索引。
-- 4. (note_id, chunk_index) 建唯一索引，保证重建索引时先删后插不会残留重复块。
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
