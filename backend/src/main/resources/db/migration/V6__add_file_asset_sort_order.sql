-- 文件作用：为课程资料增加用户自定义排序字段，并把既有资料按原先的“创建时间倒序”回填为稳定顺序。
-- 所属层次：数据库迁移脚本（Flyway V6）
-- 代码逻辑：
-- 1. file_asset 新增 sort_order（升序展示，值越小越靠前），默认 0，兼容迁移前的插入。
-- 2. 按 user_id 分区，用 created_at DESC、file_id DESC 计算 0 起始的序号回填，保持升级前用户看到的顺序。
-- 3. 新增 (user_id, sort_order, file_id) 联合索引，支持列表排序与重排后的稳定读取。
ALTER TABLE `file_asset`
  ADD COLUMN `sort_order` INT NOT NULL DEFAULT 0 AFTER `size_bytes`;

UPDATE `file_asset` AS fa
JOIN (
  SELECT `file_id`,
         ROW_NUMBER() OVER (
           PARTITION BY `user_id`
           ORDER BY `created_at` DESC, `file_id` DESC
         ) - 1 AS `position`
  FROM `file_asset`
) AS ranked ON fa.`file_id` = ranked.`file_id`
SET fa.`sort_order` = ranked.`position`;

CREATE INDEX `idx_file_asset_user_sort` ON `file_asset` (`user_id`, `sort_order`, `file_id`);
