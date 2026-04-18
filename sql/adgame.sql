CREATE DATABASE IF NOT EXISTS adgame DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE adgame;

CREATE TABLE IF NOT EXISTS app_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    openid VARCHAR(64) NOT NULL UNIQUE,
    nickname VARCHAR(50) NOT NULL,
    avatar VARCHAR(255),
    gender TINYINT DEFAULT 0,
    age INT,
    phone VARCHAR(20),
    medical_history TEXT,
    family_history TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS game_type (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(32) NOT NULL UNIQUE,
    game_name VARCHAR(50) NOT NULL,
    category VARCHAR(30) NOT NULL,
    description VARCHAR(255)
);

CREATE TABLE IF NOT EXISTS game_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    game_code VARCHAR(32) NOT NULL,
    game_name VARCHAR(50) NOT NULL,
    score INT NOT NULL,
    duration INT NOT NULL,
    completion_rate DECIMAL(5,2) NOT NULL,
    accuracy_rate DECIMAL(5,2) NOT NULL,
    difficulty_level INT DEFAULT 1,
    record_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_time(user_id, record_time),
    CONSTRAINT fk_record_user FOREIGN KEY (user_id) REFERENCES app_user(id)
);

CREATE TABLE IF NOT EXISTS health_knowledge (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(100) NOT NULL,
    summary VARCHAR(255),
    content TEXT NOT NULL,
    cover_image VARCHAR(255),
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- 后台管理系统管理员表（新增）
CREATE TABLE IF NOT EXISTS admin_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(100) NOT NULL,
    display_name VARCHAR(50) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
);

-- AI 分析结果表（新增）
CREATE TABLE IF NOT EXISTS ai_analysis_result (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    overall_score INT,
    summary TEXT,
    strengths_json TEXT,
    risks_json TEXT,
    suggestions_json TEXT,
    model_name VARCHAR(100),
    source_record_count INT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_analysis_user_time(user_id, created_at),
    CONSTRAINT fk_analysis_user FOREIGN KEY (user_id) REFERENCES app_user(id)
);

INSERT INTO game_type (code, game_name, category, description) VALUES
('memory_number', '数字记忆', '记忆训练', '观察数字后进行回忆输入'),
('logic_shape', '图形规律', '逻辑推理', '根据图形规律选择正确答案'),
('calc_quick', '快速计算', '计算训练', '完成适老化的简单算术题')
ON DUPLICATE KEY UPDATE game_name = VALUES(game_name), category = VALUES(category), description = VALUES(description);

INSERT INTO health_knowledge (title, summary, content, cover_image) VALUES
('阿尔茨海默症早期信号', '了解记忆衰退与日常异常表现。', '阿尔茨海默症早期常见表现包括近期记忆下降、重复提问、方向感变差、语言表达困难等。通过早期认知训练、规律作息、坚持社交活动，有助于降低认知退化风险。', ''),
('日常预防建议', '从饮食、运动、社交三方面进行预防。', '建议保持清淡饮食，控制油盐糖摄入；坚持散步、太极等轻量运动；主动参与家庭与社区交流；同时保持规律睡眠，长期坚持脑力训练。', ''),
('认知训练的重要性', '科学训练可以帮助维持脑功能活跃。', '记忆、逻辑、注意力与计算训练可以刺激大脑多个区域，帮助中老年人维持认知敏捷度。建议每日训练10到20分钟，逐步建立长期习惯。', '')
ON DUPLICATE KEY UPDATE summary = VALUES(summary), content = VALUES(content), cover_image = VALUES(cover_image);

-- 后台管理员初始账号（新增）
INSERT INTO admin_user (username, password, display_name) VALUES
('admin', '123456', '系统管理员')
ON DUPLICATE KEY UPDATE display_name = VALUES(display_name);
