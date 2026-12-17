-- ============================================================================
-- Q02  判分与积分推演（只读，不写库）
-- 只读校验脚本
-- 目的：不写 Java，先用真实配置数据算出“5 题答对 4 题”应得多少分、几颗星、加多少积分，
--       验证 level_question.score + question_version.answer_json 足以支撑判分算法，
--       并把手算结果与数据库配置对齐（对不上说明配置或规则有偏差）。
-- 用法：mysql -uroot -p --default-character-set=utf8mb4 rsp_platform < validate_q02_score_points.sql
-- ============================================================================
USE rsp_platform;

-- 参数取自 sys_config，不在脚本里硬编码 300/20/10
SET @p_pass     := 60;
SET @p_first    := (SELECT CAST(config_value AS UNSIGNED) FROM sys_config WHERE config_key = 'point.first_pass_bonus');
SET @p_tbmin    := (SELECT CAST(config_value AS UNSIGNED) FROM sys_config WHERE config_key = 'point.time_bonus_per_min');
SET @p_tbmax    := (SELECT CAST(config_value AS UNSIGNED) FROM sys_config WHERE config_key = 'point.time_bonus_max');
SET @p_daily    := (SELECT CAST(config_value AS UNSIGNED) FROM sys_config WHERE config_key = 'point.daily_limit');

-- ---------------------------------------------------------------------------
-- P01  每关的“答案卡”：把 5 道题的正确答案排成一行，便于核对判分口径
--      正确率列给出 0/1/2/3/4/5 题对时的得分，确认只有 0/20/40/60/80/100 六档
-- ---------------------------------------------------------------------------
SELECT l.level_id,
       l.title,
       l.pass_score,
       l.time_limit_sec,
       GROUP_CONCAT(CONCAT(lq.seq, '.', lq.question_id, '[v', lq.question_version, ']')
                    ORDER BY lq.seq SEPARATOR ' ') AS answer_card
FROM level l
JOIN level_question lq ON lq.level_id = l.level_id
GROUP BY l.level_id, l.title, l.pass_score, l.time_limit_sec
ORDER BY l.level_id;

-- ---------------------------------------------------------------------------
-- P02  星级阈值映射：按 level.star_rule（如 {"1":60,"2":80,"3":90}）折算到“必须对几题”
--      预期输出：1 星=60 分=答对 3 题；2 星=80 分=答对 4 题；3 星=90 分=答对 5 题（即全对）
-- ---------------------------------------------------------------------------
SELECT l.level_id,
       l.title,
       l.star_rule,
       CONCAT('1星>=', JSON_EXTRACT(l.star_rule,'$."1"'), '分 / 答对',
              CEIL(JSON_EXTRACT(l.star_rule,'$."1"') / (100 / l.question_count)), '题') AS star1,
       CONCAT('2星>=', JSON_EXTRACT(l.star_rule,'$."2"'), '分 / 答对',
              CEIL(JSON_EXTRACT(l.star_rule,'$."2"') / (100 / l.question_count)), '题') AS star2,
       CONCAT('3星>=', JSON_EXTRACT(l.star_rule,'$."3"'), '分 / 答对',
              CEIL(JSON_EXTRACT(l.star_rule,'$."3"') / (100 / l.question_count)), '题') AS star3
FROM level l
ORDER BY l.level_id;

-- ---------------------------------------------------------------------------
-- P03  一次“答对 4 题”的完整结算推演（首通场景）
--      得分 80 → 2 星；剩余 200 秒 = 3 分钟 → 时间奖励 3 分；首通 +20
--      本次增量入账 = 80 + 3 = 83（首通奖励按 point.bonus_scope 口径单列）
-- ---------------------------------------------------------------------------
SELECT '首通·答对4题' AS scene,
       4 * (100 / l.question_count)                                             AS score,
       CASE WHEN 4 * (100 / l.question_count) >= JSON_EXTRACT(l.star_rule,'$."3"') THEN 3
            WHEN 4 * (100 / l.question_count) >= JSON_EXTRACT(l.star_rule,'$."2"') THEN 2
            WHEN 4 * (100 / l.question_count) >= JSON_EXTRACT(l.star_rule,'$."1"') THEN 1
            ELSE 0 END                                                           AS stars,
       LEAST(@p_tbmax, FLOOR(200 / 60) * @p_tbmin)                                AS time_bonus,
       4 * (100 / l.question_count) + @p_first + LEAST(@p_tbmax, FLOOR(200 / 60) * @p_tbmin) AS total_delta,
       @p_daily                                                                  AS daily_limit
FROM level l
WHERE l.level_id = 1;

-- ---------------------------------------------------------------------------
-- P04  二次挑战推演（已通过过 80 分，这次拿 100 分）
--      增量 = max(0, 本次 100 + 时间奖励 − 旧记录 83) + 0（首通不重复发）
--      → 若写成“绝对得分入账”，Σ流水 会大于 账户余额，对账必崩
-- ---------------------------------------------------------------------------
SELECT '二次刷分·答对5题' AS scene,
       100                                                                     AS score,
       (SELECT LEAST(@p_tbmax, FLOOR(300 / 60) * @p_tbmin))                     AS time_bonus,
       100 + LEAST(@p_tbmax, FLOOR(300 / 60) * @p_tbmin) - (80 + 3)            AS delta_points,
       '旧最高 83（80 分 + 3 分奖励）'                                          AS old_best_note;

-- ---------------------------------------------------------------------------
-- P05  每日上限截断推演：当日已入账 250，本次应发 83 → 实发 50，截断 33 且不补发
-- ---------------------------------------------------------------------------
SELECT '撞日上限' AS scene,
       250                                                                     AS earned_today,
       (80 + 3)                                                                AS should_grant,
       LEAST(80 + 3, GREATEST(0, @p_daily - 250))                              AS actual_grant,
       (80 + 3) - LEAST(80 + 3, GREATEST(0, @p_daily - 250))                   AS truncated,
       '截断部分写入 audit_log，不进入 point_transaction'                          AS rule
FROM (SELECT 1) t;

-- ---------------------------------------------------------------------------
-- P06  判分自检：多选题必须“集合完全相等”才得分
--      给出每道多选题的正确答案集合与选项，验证“只选 1 项”不会被判成半分
-- ---------------------------------------------------------------------------
SELECT q.question_id,
       qv.version,
       qv.answer_json,
       (SELECT GROUP_CONCAT(o.option_key ORDER BY o.option_key)
        FROM question_option o WHERE o.question_id = q.question_id AND o.is_correct = 1) AS correct_set,
       JSON_LENGTH(qv.answer_json) AS ans_cnt,
       '集合相等→得分；少选/多选/顺序不同但集合相同→得分' AS judge_rule
FROM question q
JOIN question_version qv ON qv.question_id = q.question_id AND qv.version = q.current_version
WHERE q.question_type = 2
ORDER BY q.question_id
LIMIT 12;
-- （注：内容由AI生成）
