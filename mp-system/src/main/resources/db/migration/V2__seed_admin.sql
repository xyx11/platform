-- Minimal bootstrap data: one administrator account and role.
-- Password: admin123 (BCrypt). Change it immediately after first login.
INSERT INTO sys_user (user_id, dept_id, username, password, nickname, status, create_time)
VALUES (1, NULL, 'admin', '$2a$10$gnf4bfZ7GyEVxDfgO6de/.2nO7OK98oCazeOLiQX.3lXD4Px0gMhS', '管理员', 1, NOW())
ON DUPLICATE KEY UPDATE username = username;

INSERT INTO sys_role (role_id, role_name, role_code, description, status, sort, create_time)
VALUES (1, '超级管理员', 'admin', '系统内置管理员角色', 1, 1, NOW())
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name);

INSERT INTO sys_user_role (user_id, role_id)
VALUES (1, 1)
ON DUPLICATE KEY UPDATE user_id = user_id;
