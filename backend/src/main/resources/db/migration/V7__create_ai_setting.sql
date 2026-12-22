-- 文件作用：创建在线 AI 配置的单例表，保存管理员覆盖 provider/baseUrl/model 以及 AES-GCM 加密后的 API Key。
-- 所属层次：数据库迁移脚本（Flyway V7）
-- 代码逻辑：
-- 1. setting_id 固定为 1，配合 CHECK 约束保证全表最多一行；没有行时表示完全使用环境变量/默认配置。
-- 2. api_key_ciphertext 存 "v1:<base64(iv+ciphertext+tag)>"，不存明文；为空时回退环境变量中的 Key。
-- 3. updated_by / updated_at / api_key_updated_at 仅用于审计与展示，不记录密钥内容。
CREATE TABLE `ai_setting` (
  `setting_id`           TINYINT      NOT NULL,
  `provider`             VARCHAR(32)  NOT NULL,
  `base_url`             VARCHAR(500) NOT NULL,
  `model`                VARCHAR(100) NOT NULL,
  `api_key_ciphertext`   TEXT         NULL,
  `api_key_updated_at`   DATETIME     NULL,
  `updated_by`           BIGINT       NULL,
  `updated_at`           DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`setting_id`),
  CONSTRAINT `chk_ai_setting_singleton` CHECK (`setting_id` = 1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
