-- ============================================================================
-- Q04  约束真实生效验证（写入型 · 全程事务 + 末尾 ROLLBACK，不留脏数据）
-- 约束验证脚本（写入型，事务末尾 ROLLBACK，不留脏数据）
--
-- 【怎么跑】必须用 --force，让报错后继续执行下一条：
--   mysql --force -uroot -p --default-character-set=utf8mb4 rsp_platform < validate_q04_constraints.sql
--
-- 【怎么判】T01 无报错 = 通过；T02—T07 每条都“报错” = 通过（报错说明数据库拦住了）。
--           若某条没报错而是插入成功，说明该约束没建上，属 A 级缺陷，需退回数据库设计方。
--
-- 【首次运行提示】若 T01 报“Field 'xxx' doesn't have a default value”，
--   说明 attempt 还有 NOT NULL 列未赋值，照 db/01_tables.sql 补进 T01 的列清单即可，
--   其余语句结构不用改。
-- ============================================================================
USE rsp_platform;

-- 取一个真实存在的玩家和关卡（不硬编码 ID）
SET @uid := (SELECT user_id FROM `user` WHERE username = 'demo' LIMIT 1);
SET @lid := 1;
SET @today := DATE(UTC_TIMESTAMP() + INTERVAL 8 HOUR);   -- 业务日 = 北京日期，与代码口径一致

START TRANSACTION;

-- ---------------------------------------------------------------------------
-- T01  基线：正常插入一条进行中的尝试        预期：成功（无输出）
-- ---------------------------------------------------------------------------
INSERT INTO attempt (user_id, level_id, attempt_date, retry_no, status,
                     start_time, total_count, idempotency_key)
VALUES (@uid, @lid, @today, 1, 0, UTC_TIMESTAMP(), 5, CONCAT('R4TEST-', UUID()));

SET @aid := LAST_INSERT_ID();
SELECT 'T01 基线插入成功' AS step, @aid AS attempt_id, @uid AS user_id, @today AS business_day;

-- ---------------------------------------------------------------------------
-- T02  分数越界 120                       预期：报 ck_attempt_score
-- ---------------------------------------------------------------------------
UPDATE attempt SET score = 120 WHERE attempt_id = @aid;
SELECT 'T02 未报错→CHECK 缺失（A级缺陷）' AS step;

-- ---------------------------------------------------------------------------
-- T03  星级越界 4                         预期：报 ck_attempt_stars
-- ---------------------------------------------------------------------------
UPDATE attempt SET stars = 4 WHERE attempt_id = @aid;
SELECT 'T03 未报错→CHECK 缺失（A级缺陷）' AS step;

-- ---------------------------------------------------------------------------
-- T04  同一天同一关第 4 次（retry_no=4 > 3） 预期：报 uk_attempt_day 或 CHECK
-- ---------------------------------------------------------------------------
INSERT INTO attempt (user_id, level_id, attempt_date, retry_no, status,
                     start_time, total_count, idempotency_key)
VALUES (@uid, @lid, @today, 4, 0, UTC_TIMESTAMP(), 5, CONCAT('R4TEST4-', UUID()));
SELECT 'T04 未报错→每日次数无数据库兜底（A级缺陷）' AS step;

-- ---------------------------------------------------------------------------
-- T05  重复的幂等键                        预期：报 uk_attempt_idem
-- ---------------------------------------------------------------------------
SET @idem := (SELECT idempotency_key FROM attempt WHERE attempt_id = @aid);
INSERT INTO attempt (user_id, level_id, attempt_date, retry_no, status,
                     start_time, total_count, idempotency_key)
VALUES (@uid, @lid, @today, 2, 0, UTC_TIMESTAMP(), 5, @idem);
SELECT 'T05 未报错→幂等唯一键缺失（A级缺陷）' AS step;

-- ---------------------------------------------------------------------------
-- T06  审计日志不可改                      预期：报 audit_log is append-only: UPDATE is forbidden
-- ---------------------------------------------------------------------------
UPDATE audit_log SET action = 'tampered' WHERE audit_id = (SELECT MIN(audit_id) FROM audit_log);
SELECT 'T06 未报错→防篡改触发器缺失（A级缺陷）' AS step;

-- ---------------------------------------------------------------------------
-- T07  积分账户余额不得为负                 预期：报 ck_point_account_balance
-- ---------------------------------------------------------------------------
UPDATE point_account SET balance = -1 WHERE user_id = @uid;
SELECT 'T07 未报错→余额非负 CHECK 缺失' AS step;

-- ---------------------------------------------------------------------------
-- 收尾：全部回滚，数据库回到执行前状态
-- ---------------------------------------------------------------------------
ROLLBACK;

SELECT 'Q04 演练结束，已回滚' AS step,
       (SELECT COUNT(*) FROM attempt WHERE idempotency_key LIKE 'R4TEST%') AS residue_should_be_0;
-- （注：内容由AI生成）
