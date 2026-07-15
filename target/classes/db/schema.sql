-- ============================================
-- Cloud Disk Database Schema
-- H2 Database with MySQL Compatibility Mode
-- ============================================

-- Users table
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '用户ID',
    username VARCHAR(50) NOT NULL UNIQUE COMMENT '用户名',
    password VARCHAR(255) NOT NULL COMMENT '密码',
    nickname VARCHAR(50) COMMENT '昵称',
    avatar VARCHAR(255) COMMENT '头像URL',
    status TINYINT DEFAULT 1 COMMENT '状态: 1-正常, 0-禁用',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间'
);

-- Files table (disk files and folders)
CREATE TABLE IF NOT EXISTS files (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '文件ID',
    user_id BIGINT NOT NULL COMMENT '所属用户ID',
    parent_id BIGINT DEFAULT 0 COMMENT '父目录ID, 0表示根目录',
    name VARCHAR(255) NOT NULL COMMENT '文件/文件夹名称',
    type VARCHAR(10) NOT NULL DEFAULT 'FILE' COMMENT '类型: FOLDER-文件夹, FILE-文件',
    file_size BIGINT DEFAULT 0 COMMENT '文件大小(字节)',
    file_path VARCHAR(500) COMMENT '文件存储路径',
    content_type VARCHAR(100) COMMENT '文件MIME类型',
    status TINYINT DEFAULT 1 COMMENT '状态: 1-正常, 0-删除',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_files_user_id (user_id),
    INDEX idx_files_parent_id (parent_id),
    INDEX idx_files_user_parent (user_id, parent_id)
);

-- Shares table
CREATE TABLE IF NOT EXISTS shares (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '分享ID',
    user_id BIGINT NOT NULL COMMENT '分享用户ID',
    file_id BIGINT NOT NULL COMMENT '分享的文件ID',
    share_code VARCHAR(20) NOT NULL UNIQUE COMMENT '分享短码',
    share_type VARCHAR(10) NOT NULL DEFAULT 'PUBLIC' COMMENT '分享类型: PUBLIC-公开, PRIVATE-私密',
    password VARCHAR(50) COMMENT '分享密码(私密分享)',
    expire_time TIMESTAMP COMMENT '过期时间, NULL表示永久有效',
    view_count INT DEFAULT 0 COMMENT '访问次数',
    status TINYINT DEFAULT 1 COMMENT '状态: 1-有效, 0-已取消',
    create_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_shares_share_code (share_code),
    INDEX idx_shares_user_id (user_id),
    INDEX idx_shares_file_id (file_id)
);
