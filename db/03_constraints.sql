-- =====================================================================
-- CHECK 约束（人员2 文档 6.3 节 · 人员3 代建）
-- 幂等：已存在则跳过
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 < 03_constraints.sql
-- =====================================================================
USE rsp_platform;

DROP PROCEDURE IF EXISTS rsp_add_check;
DELIMITER $$
CREATE PROCEDURE rsp_add_check(IN tbl VARCHAR(64), IN cname VARCHAR(64), IN expr VARCHAR(500))
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM information_schema.table_constraints
        WHERE constraint_schema = DATABASE()
          AND table_name = tbl
          AND constraint_name = cname
    ) THEN
        SET @s = CONCAT('ALTER TABLE `', tbl, '` ADD CONSTRAINT `', cname, '` CHECK (', expr, ')');
        PREPARE st FROM @s;
        EXECUTE st;
        DEALLOCATE PREPARE st;
    END IF;
END$$
DELIMITER ;

CALL rsp_add_check('user',           'ck_user_status',        'status IN (0,1,2)');
CALL rsp_add_check('story',          'ck_story_publish',      'publish_status IN (0,1,2,3)');
CALL rsp_add_check('chapter',        'ck_chapter_status',     'status IN (0,1,2)');
CALL rsp_add_check('level',          'ck_level_status',       'status IN (0,1,2)');
CALL rsp_add_check('question',       'ck_question_type',      'question_type IN (1,2,3)');
CALL rsp_add_check('question',       'ck_question_status',    'status IN (0,1,2,9)');
CALL rsp_add_check('attempt',        'ck_attempt_score',      'score IS NULL OR (score BETWEEN 0 AND 100)');
CALL rsp_add_check('attempt',        'ck_attempt_stars',      'stars IS NULL OR (stars BETWEEN 0 AND 3)');
CALL rsp_add_check('attempt',        'ck_attempt_status',     'status IN (0,1,2,3)');
CALL rsp_add_check('level_progress', 'ck_progress_status',    'status BETWEEN 0 AND 4');
CALL rsp_add_check('point_account',  'ck_point_account_balance', 'balance >= 0');
CALL rsp_add_check('point_transaction', 'ck_txn_biztype',     'biz_type BETWEEN 1 AND 7');
CALL rsp_add_check('question_option','ck_option_key',         "option_key IN ('A','B','C','D','E','F')");
CALL rsp_add_check('question_knowledge','ck_qk_weight',       'weight BETWEEN 0.5 AND 2.0');

DROP PROCEDURE IF EXISTS rsp_add_check;

SELECT COUNT(*) AS check_constraint_count
FROM information_schema.table_constraints
WHERE constraint_schema = 'rsp_platform' AND constraint_type = 'CHECK';
