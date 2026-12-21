-- ======================================================================
-- 迁移 02：员工账号表（登录用）
--
-- 只在已有 restaurant_db 上执行一次。全新环境请直接跑 schema.sql。
-- 运行：mysql -u root -p --default-character-set=utf8mb4 < sql/migration_02_staff.sql
--
-- 密码存 SHA-256 十六进制，不存明文。这是本期的最低要求，
-- 生产环境应当换 bcrypt / Argon2 并加盐，仓库里写清楚这是已知缺口。
-- 列名用 role_name 而不是 role：ROLE 在 MySQL 8 里是保留字。
-- ======================================================================
SET NAMES utf8mb4;
USE restaurant_db;

CREATE TABLE IF NOT EXISTS STAFF (
  staff_id      INT         NOT NULL AUTO_INCREMENT,
  username      VARCHAR(32) NOT NULL,
  password_hash CHAR(64)    NOT NULL COMMENT 'SHA-256 十六进制',
  display_name  VARCHAR(32) NOT NULL,
  role_name     VARCHAR(16) NOT NULL DEFAULT 'WAITER' COMMENT 'MANAGER/WAITER/RECEPTION',
  CONSTRAINT pk_staff         PRIMARY KEY (staff_id),
  CONSTRAINT uq_staff_username UNIQUE (username),
  CONSTRAINT chk_staff_role   CHECK (role_name IN ('MANAGER','WAITER','RECEPTION'))
) ENGINE=InnoDB COMMENT='员工账号';

-- 演示账号：admin / admin123。密码只以哈希形式出现，仓库里没有明文密码。
INSERT INTO STAFF (username, password_hash, display_name, role_name)
VALUES ('admin', SHA2('admin123', 256), '值班经理', 'MANAGER')
ON DUPLICATE KEY UPDATE display_name = VALUES(display_name);
