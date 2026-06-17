-- MySQL 8.0 判断字段不存在再添加 session_id
SET @exist = (SELECT COUNT(*) FROM INFORMATION_SCHEMA.COLUMNS
              WHERE TABLE_SCHEMA = DATABASE()
                AND TABLE_NAME = 'qa_history'
                AND COLUMN_NAME = 'session_id');
SET @sql = IF(@exist = 0,
              'ALTER TABLE qa_history ADD COLUMN session_id VARCHAR(255) NOT NULL DEFAULT ''default_session'';',
              'SELECT ''session_id 字段已存在，无需新增'' AS msg;');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 为旧数据填充唯一会话ID（不会覆盖已有合法session_id）
UPDATE qa_history
SET session_id = CONCAT('legacy_session_', id)
WHERE session_id = 'default_session';

-- 创建问答缓存表（不存在才创建）
CREATE TABLE IF NOT EXISTS qa_cache (
                                        id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                        question VARCHAR(1000) NOT NULL,
                                        answer VARCHAR(4000) NOT NULL,
                                        access_count INT NOT NULL DEFAULT 0,
                                        last_access_time DATETIME NOT NULL,
                                        create_time DATETIME NOT NULL,
                                        update_time DATETIME NOT NULL,
                                        session_id VARCHAR(100),
                                        INDEX idx_question (question(255)),
                                        INDEX idx_access_count (access_count),
                                        INDEX idx_last_access_time (last_access_time),
                                        INDEX idx_session_id (session_id)
);

-- 创建知识库表（不存在才创建）
CREATE TABLE IF NOT EXISTS knowledge (
                                         id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                         question VARCHAR(1000) NOT NULL,
                                         answer VARCHAR(4000) NOT NULL,
                                         create_time DATETIME NOT NULL,
                                         update_time DATETIME NOT NULL,
                                         is_active BOOLEAN NOT NULL DEFAULT TRUE,
                                         INDEX idx_question (question(255)),
                                         INDEX idx_is_active (is_active)
);