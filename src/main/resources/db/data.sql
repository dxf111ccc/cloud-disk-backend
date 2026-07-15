-- ============================================
-- Cloud Disk Initial Test Data
-- ============================================

-- Users (password: 123456, using BCrypt hash)
-- BCrypt hash of "123456"
INSERT INTO users (username, password, nickname, avatar, status) VALUES
('user1', '$2b$10$qNi2QvB0RMkK7iKghJLDue7FaJ4C5m3SaCYNL4lj7yeyu5vep593m', '用户一', '/img/avatar1.png', 1),
('user2', '$2b$10$qNi2QvB0RMkK7iKghJLDue7FaJ4C5m3SaCYNL4lj7yeyu5vep593m', '用户二', '/img/avatar2.png', 1);

-- Root folders for user1
INSERT INTO files (user_id, parent_id, name, type, file_size, file_path, content_type, status) VALUES
-- user1 root level folders
(1, 0, '我的文档', 'FOLDER', 0, NULL, NULL, 1),
(1, 0, '图片', 'FOLDER', 0, NULL, NULL, 1),
(1, 0, '音乐', 'FOLDER', 0, NULL, NULL, 1),
(1, 0, '视频', 'FOLDER', 0, NULL, NULL, 1),
(1, 0, '下载', 'FOLDER', 0, NULL, NULL, 1),

-- 我的文档 subfolders and files
(1, 1, '工作文档', 'FOLDER', 0, NULL, NULL, 1),
(1, 1, '个人文档', 'FOLDER', 0, NULL, NULL, 1),
(1, 1, '项目计划.xlsx', 'FILE', 102400, 'user1/1/project_plan.xlsx', 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', 1),
(1, 1, '会议记录.docx', 'FILE', 51200, 'user1/1/meeting_notes.docx', 'application/vnd.openxmlformats-officedocument.wordprocessingml.document', 1),

-- 图片 subfolders and files
(1, 2, '旅行照片', 'FOLDER', 0, NULL, NULL, 1),
(1, 2, '头像', 'FOLDER', 0, NULL, NULL, 1),
(1, 2, '风景.jpg', 'FILE', 2048000, 'user1/2/landscape.jpg', 'image/jpeg', 1),
(1, 2, '截图.png', 'FILE', 512000, 'user1/2/screenshot.png', 'image/png', 1),

-- 音乐 files
(1, 3, '流行音乐', 'FOLDER', 0, NULL, NULL, 1),
(1, 3, '古典音乐', 'FOLDER', 0, NULL, NULL, 1),
(1, 3, '歌曲1.mp3', 'FILE', 5242880, 'user1/3/song1.mp3', 'audio/mpeg', 1),
(1, 3, '歌曲2.mp3', 'FILE', 4194304, 'user1/3/song2.mp3', 'audio/mpeg', 1),

-- 视频 files
(1, 4, '电影', 'FOLDER', 0, NULL, NULL, 1),
(1, 4, '教程视频.mp4', 'FILE', 104857600, 'user1/4/tutorial.mp4', 'video/mp4', 1),

-- 下载 files
(1, 5, '软件安装包.exe', 'FILE', 52428800, 'user1/5/software.exe', 'application/octet-stream', 1),

-- user2 root level folders
(2, 0, '我的文档', 'FOLDER', 0, NULL, NULL, 1),
(2, 0, '图片', 'FOLDER', 0, NULL, NULL, 1),
(2, 0, '音乐', 'FOLDER', 0, NULL, NULL, 1);

-- Shares (2 share links)
INSERT INTO shares (user_id, file_id, share_code, share_type, password, expire_time, view_count, status) VALUES
-- Public share: 风景.jpg
(1, 12, 'ABC12345', 'PUBLIC', NULL, NULL, 15, 1),
-- Private share with password: 项目计划.xlsx, expires in 7 days
(1, 8, 'XYZ98765', 'PRIVATE', '1234', DATEADD('DAY', 7, CURRENT_TIMESTAMP), 3, 1);
