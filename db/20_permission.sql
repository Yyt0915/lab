-- =====================================================================
-- 数据库账号与最小权限（人员2 阶段二交付物 · 人员3 代建，待人员2 复核）
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 < 20_permission.sql
-- 说明：
--   rsp_admin  本库 ALL        建表 / 改表 / 迁移（仅运维持有）
--   rsp_app    SELECT/INSERT/UPDATE/DELETE   应用连接池（无 DDL 权限）
--   rsp_read   SELECT          报表、导出、审计查询
-- =====================================================================

CREATE USER IF NOT EXISTS 'rsp_admin'@'localhost' IDENTIFIED BY 'RspAdmin@2026';
CREATE USER IF NOT EXISTS 'rsp_app'@'localhost'   IDENTIFIED BY 'RspApp@2026';
CREATE USER IF NOT EXISTS 'rsp_read'@'localhost'  IDENTIFIED BY 'RspRead@2026';

CREATE USER IF NOT EXISTS 'rsp_admin'@'%' IDENTIFIED BY 'RspAdmin@2026';
CREATE USER IF NOT EXISTS 'rsp_app'@'%'   IDENTIFIED BY 'RspApp@2026';
CREATE USER IF NOT EXISTS 'rsp_read'@'%'  IDENTIFIED BY 'RspRead@2026';

-- 运维账号：本库全部权限，但不给全局权限
GRANT ALL PRIVILEGES ON rsp_platform.* TO 'rsp_admin'@'localhost';
GRANT ALL PRIVILEGES ON rsp_platform.* TO 'rsp_admin'@'%';

-- 应用账号：只有 DML，没有 CREATE / DROP / ALTER
GRANT SELECT, INSERT, UPDATE, DELETE ON rsp_platform.* TO 'rsp_app'@'localhost';
GRANT SELECT, INSERT, UPDATE, DELETE ON rsp_platform.* TO 'rsp_app'@'%';

-- 只读账号
GRANT SELECT ON rsp_platform.* TO 'rsp_read'@'localhost';
GRANT SELECT ON rsp_platform.* TO 'rsp_read'@'%';

FLUSH PRIVILEGES;

-- 验收：应看到 rsp_app 只有 SELECT/INSERT/UPDATE/DELETE
SHOW GRANTS FOR 'rsp_app'@'%';
SHOW GRANTS FOR 'rsp_read'@'%';
SHOW GRANTS FOR 'rsp_admin'@'%';
