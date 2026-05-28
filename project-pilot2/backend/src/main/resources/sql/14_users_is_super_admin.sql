-- Add missing column used by backend entity mapping.
-- MySQL 5.7 doesn't support IF NOT EXISTS for ADD COLUMN / CREATE INDEX.
-- Apply conditionally in scripts (see backend/scripts/smoke-test.ps1).

ALTER TABLE `users`
  ADD COLUMN `is_super_admin` TINYINT DEFAULT 0 COMMENT '是否超级管理员：0=否，1=是';

CREATE INDEX `idx_is_super_admin` ON `users` (`is_super_admin`);

