-- 文件作用：创建笔记相关的四张核心表：文件夹、标签、笔记、笔记-标签关联。
-- 所属层次：数据库迁移脚本（Flyway V2）
-- 代码逻辑：
-- 1. folder 用 parent_id 自引用构成树形结构，并额外生成存储列 parent_key = IFNULL(parent_id, 0) 参与唯一索引，
--    解决 MySQL 唯一索引中 NULL 不参与去重、导致顶层同名文件夹可以重复创建的问题。
-- 2. tag 以 (user_id, name) 唯一，保证同一用户下标签不重名。
-- 3. note 存标题、Markdown 正文、content_version（乐观锁）、index_status（索引状态机 PENDING/PROCESSING/INDEXED/FAILED）、
--    is_deleted（软删除），并建立 (user_id, is_deleted, updated_at) 索引覆盖列表查询的过滤与排序。
-- 4. note_tag 是 note 与 tag 的多对多关联表，主键 (note_id, tag_id)，并为 tag_id 建索引以支持按标签反查笔记。
-- 5. 各表外键分别指向 user / folder / note，保证引用完整性，删除父行前必须先清理子行。
CREATE TABLE `folder` (
  `folder_id`  BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`    BIGINT       NOT NULL,
  `parent_id`  BIGINT       NULL,
  `parent_key` BIGINT       GENERATED ALWAYS AS (IFNULL(`parent_id`, 0)) STORED,
  `name`       VARCHAR(50)  NOT NULL,
  `created_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`folder_id`),
  UNIQUE KEY `uk_folder_user_parent_name` (`user_id`, `parent_key`, `name`),
  KEY `idx_folder_user_parent` (`user_id`, `parent_id`),
  CONSTRAINT `fk_folder_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`),
  CONSTRAINT `fk_folder_parent` FOREIGN KEY (`parent_id`) REFERENCES `folder` (`folder_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `tag` (
  `tag_id`     BIGINT      NOT NULL AUTO_INCREMENT,
  `user_id`    BIGINT      NOT NULL,
  `name`       VARCHAR(50) NOT NULL,
  `created_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`tag_id`),
  UNIQUE KEY `uk_tag_user_name` (`user_id`, `name`),
  CONSTRAINT `fk_tag_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `note` (
  `note_id`         BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`         BIGINT       NOT NULL,
  `folder_id`       BIGINT       NULL,
  `title`           VARCHAR(200) NOT NULL,
  `content_md`      LONGTEXT     NULL,
  `content_version` INT          NOT NULL DEFAULT 1,
  `index_status`    VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
  `is_deleted`      TINYINT      NOT NULL DEFAULT 0,
  `created_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  `updated_at`      DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`note_id`),
  KEY `idx_note_user_deleted_updated` (`user_id`, `is_deleted`, `updated_at`),
  KEY `idx_note_user_folder` (`user_id`, `folder_id`),
  CONSTRAINT `fk_note_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`user_id`),
  CONSTRAINT `fk_note_folder` FOREIGN KEY (`folder_id`) REFERENCES `folder` (`folder_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `note_tag` (
  `note_id` BIGINT NOT NULL,
  `tag_id`  BIGINT NOT NULL,
  PRIMARY KEY (`note_id`, `tag_id`),
  KEY `idx_note_tag_tag` (`tag_id`),
  CONSTRAINT `fk_note_tag_note` FOREIGN KEY (`note_id`) REFERENCES `note` (`note_id`),
  CONSTRAINT `fk_note_tag_tag` FOREIGN KEY (`tag_id`) REFERENCES `tag` (`tag_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
