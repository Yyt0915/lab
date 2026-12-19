-- =====================================================================
-- 视图与触发器（5 个视图 + 2 个审计触发器）
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 rsp_platform < 02_views.sql
-- =====================================================================
USE rsp_platform;

-- 1. 关卡地图：关卡 + 章节 + 本人进度
CREATE OR REPLACE VIEW v_level_map AS
SELECT l.level_id,
       l.chapter_id,
       c.title            AS chapter_title,
       l.title,
       l.sort_no,
       l.question_count,
       l.time_limit_sec,
       l.pass_score,
       lp.user_id,
       -- 接口契约口径：状态只输出 0—3；库里的 4（未通过）对外映射为 1（已解锁，可重试）
       CASE COALESCE(lp.status, 0) WHEN 4 THEN 1 ELSE COALESCE(lp.status, 0) END AS status,
       COALESCE(lp.best_score, 0) AS best_score,
       COALESCE(lp.best_stars, 0) AS best_stars
FROM level l
JOIN chapter c ON c.chapter_id = l.chapter_id
LEFT JOIN level_progress lp ON lp.level_id = l.level_id
WHERE l.is_deleted = 0;

-- 2. 知识溯源：题目 → 知识点 → 章节 → 史料
CREATE OR REPLACE VIEW v_question_trace AS
SELECT q.question_id,
       q.stem,
       kp.knowledge_id,
       kp.knowledge_name,
       c.chapter_id,
       c.title AS chapter_title,
       sm.source_id,
       sm.title AS source_title,
       qs.quote
FROM question q
JOIN question_knowledge qk ON qk.question_id = q.question_id
JOIN knowledge_point kp    ON kp.knowledge_id = qk.knowledge_id
JOIN chapter c             ON c.chapter_id = kp.chapter_id
LEFT JOIN question_source qs ON qs.question_id = q.question_id
LEFT JOIN source_material sm ON sm.source_id = qs.source_id;

-- 3. 错题本：答题记录中答错的题
CREATE OR REPLACE VIEW v_wrong_question AS
SELECT ar.user_id,
       ar.question_id,
       ar.answer_content,
       ar.answered_at,
       aq.attempt_id,
       a.level_id
FROM (
    SELECT at.user_id, ar2.question_id, ar2.answer_content, ar2.answered_at, ar2.attempt_question_id
    FROM answer_record ar2
    JOIN attempt_question aq2 ON aq2.attempt_question_id = ar2.attempt_question_id
    JOIN attempt at ON at.attempt_id = aq2.attempt_id
    WHERE ar2.is_correct = 0
) ar
JOIN attempt_question aq ON aq.attempt_question_id = ar.attempt_question_id
JOIN attempt a ON a.attempt_id = aq.attempt_id;

-- 4. 掌握度：按用户与知识点聚合（简化版：正确率）
CREATE OR REPLACE VIEW v_user_mastery AS
SELECT a.user_id,
       qk.knowledge_id,
       ROUND(100 * SUM(ar.is_correct) / COUNT(*), 2) AS mastery,
       COUNT(*) AS sample_count
FROM answer_record ar
JOIN attempt_question aq ON aq.attempt_question_id = ar.attempt_question_id
JOIN attempt a ON a.attempt_id = aq.attempt_id
JOIN question_knowledge qk ON qk.question_id = ar.question_id
WHERE a.status IN (1, 2)
GROUP BY a.user_id, qk.knowledge_id;

-- 5. 总榜：积分 + 正确率 + 平均用时（仅统计正常状态账号；禁用/注销、未答过题的账号不上榜）
CREATE OR REPLACE VIEW v_leaderboard_total AS
SELECT u.user_id,
       u.nickname,
       COALESCE(pa.balance, 0) AS total_points,
       COALESCE(ROUND(100 * SUM(ar.is_correct) / COUNT(ar.answer_id), 2), 0) AS correct_rate,
       COALESCE(ROUND(AVG(a.duration_sec), 0), 0) AS avg_duration
FROM user u
LEFT JOIN point_account pa ON pa.user_id = u.user_id
LEFT JOIN attempt a ON a.user_id = u.user_id AND a.status IN (1, 2)
LEFT JOIN attempt_question aq ON aq.attempt_id = a.attempt_id
LEFT JOIN answer_record ar ON ar.attempt_question_id = aq.attempt_question_id
WHERE u.status = 0
GROUP BY u.user_id, u.nickname, pa.balance
HAVING COUNT(ar.answer_id) > 0;

-- 审计日志：只插不改
DROP TRIGGER IF EXISTS trg_audit_log_no_update;
CREATE TRIGGER trg_audit_log_no_update
BEFORE UPDATE ON audit_log
FOR EACH ROW
SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'audit_log is append-only: UPDATE is forbidden';

DROP TRIGGER IF EXISTS trg_audit_log_no_delete;
CREATE TRIGGER trg_audit_log_no_delete
BEFORE DELETE ON audit_log
FOR EACH ROW
SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = 'audit_log is append-only: DELETE is forbidden';
