-- ============================================================================
-- Q01  题库与关卡配置质量校验（判分能否跑通的前提）
-- 只读校验脚本
-- 用法：mysql -uroot -p --default-character-set=utf8mb4 rsp_platform < validate_q01_question_level.sql
-- 判定：每条查询返回 0 行 = 通过；返回非 0 行 = 有缺陷，按 comment 修数据
-- 说明：C01—C05 是硬错误（判分会算错或不一致），C06—C07 是警告（内容不规范）
-- ============================================================================
USE rsp_platform;

-- ---------------------------------------------------------------------------
-- C01  每关必须 5 题、总分必须 100
-- ---------------------------------------------------------------------------
SELECT 'C01 关卡题数或总分不符（应为 5 题 / 100 分）' AS issue,
       l.level_id, l.title,
       COUNT(*)            AS q_cnt,
       SUM(lq.score)       AS total_score,
       l.question_count    AS declared_cnt,
       l.pass_score
FROM level l
JOIN level_question lq ON lq.level_id = l.level_id
GROUP BY l.level_id, l.title, l.question_count, l.pass_score
HAVING COUNT(*) <> 5 OR SUM(lq.score) <> 100 OR l.question_count <> 5;

-- ---------------------------------------------------------------------------
-- C02  level_question 的题目版本必须在 question_version 中存在
--      （复合外键本应保证，这里验证外键真的建上了）
-- ---------------------------------------------------------------------------
SELECT 'C02 关卡引用了不存在的题目版本' AS issue,
       lq.level_id, lq.question_id, lq.question_version
FROM level_question lq
LEFT JOIN question_version qv
       ON qv.question_id = lq.question_id AND qv.version = lq.question_version
WHERE qv.question_id IS NULL;

-- ---------------------------------------------------------------------------
-- C03  选项数量：单选/多选 2—6 个（预期 4），判断题恰 2 个
-- ---------------------------------------------------------------------------
SELECT 'C03 选项数量不符合题型规则' AS issue,
       q.question_id, q.question_type,
       COUNT(o.option_id) AS opt_cnt
FROM question q
LEFT JOIN question_option o ON o.question_id = q.question_id
GROUP BY q.question_id, q.question_type
HAVING (q.question_type = 3 AND COUNT(o.option_id) <> 2)
    OR (q.question_type IN (1,2) AND COUNT(o.option_id) NOT BETWEEN 2 AND 6)
    OR (q.question_type IN (1,2) AND COUNT(o.option_id) = 0);

-- ---------------------------------------------------------------------------
-- C04  答案条数：单选/判断恰 1 项，多选 >= 2 项
-- ---------------------------------------------------------------------------
SELECT 'C04 正确答案条数与题型不符' AS issue,
       q.question_id, q.question_type,
       qv.version,
       JSON_LENGTH(qv.answer_json) AS ans_cnt,
       qv.answer_json
FROM question q
JOIN question_version qv
     ON qv.question_id = q.question_id AND qv.version = q.current_version
WHERE (q.question_type IN (1,3) AND JSON_LENGTH(qv.answer_json) <> 1)
   OR (q.question_type = 2     AND JSON_LENGTH(qv.answer_json) < 2);

-- ---------------------------------------------------------------------------
-- C05  answer_json 中的每个 key 都必须真实存在于该题选项
--      （否则“显示正确答案”会指到一个不存在的选项）
-- ---------------------------------------------------------------------------
SELECT 'C05 答案 key 不在选项内' AS issue,
       qv.question_id, qv.version, a.k AS bad_key
FROM question_version qv
JOIN JSON_TABLE(qv.answer_json, '$[*]' COLUMNS (k VARCHAR(2) PATH '$')) a
LEFT JOIN question_option o
       ON o.question_id = qv.question_id AND o.option_key = a.k
WHERE o.option_id IS NULL;

-- ---------------------------------------------------------------------------
-- C06  双源一致：选项表 is_correct 的集合 == answer_json 集合
--      不一致时“判分用 A、展示用 B”，是最隐蔽的错误
-- ---------------------------------------------------------------------------
WITH opt_set AS (
    SELECT o.question_id,
           GROUP_CONCAT(o.option_key ORDER BY o.option_key SEPARATOR ',') AS keyset
    FROM question_option o
    WHERE o.is_correct = 1
    GROUP BY o.question_id
), ver_set AS (
    SELECT qv.question_id,
           (SELECT GROUP_CONCAT(JSON_UNQUOTE(j.k) ORDER BY JSON_UNQUOTE(j.k) SEPARATOR ',')
            FROM JSON_TABLE(qv.answer_json, '$[*]' COLUMNS (k VARCHAR(2) PATH '$')) j) AS keyset
    FROM question_version qv
    JOIN question q ON q.question_id = qv.question_id AND qv.version = q.current_version
)
SELECT 'C06 is_correct 与 answer_json 不一致' AS issue,
       q.question_id, v.version,
       IFNULL(o.keyset,'(空)') AS opt_correct_keys,
       v.keyset               AS answer_json_keys
FROM question q
JOIN ver_set v ON v.question_id = q.question_id
LEFT JOIN opt_set o ON o.question_id = q.question_id
WHERE IFNULL(o.keyset,'') <> IFNULL(v.keyset,'');

-- ---------------------------------------------------------------------------
-- C07  溯源完整性：每题必须挂知识点、史料；每题必须有解析
-- ---------------------------------------------------------------------------
SELECT 'C07 题目缺少知识点/史料/解析' AS issue,
       q.question_id, q.stem,
       (SELECT COUNT(*) FROM question_knowledge qk WHERE qk.question_id = q.question_id) AS kn_cnt,
       (SELECT COUNT(*) FROM question_source   qs WHERE qs.question_id = q.question_id) AS src_cnt,
       IF(IFNULL(q.analysis,'') = '', '解析为空', '解析已填') AS analysis_flag
FROM question q
WHERE (SELECT COUNT(*) FROM question_knowledge qk WHERE qk.question_id = q.question_id) = 0
   OR (SELECT COUNT(*) FROM question_source   qs WHERE qs.question_id = q.question_id) = 0
   OR IFNULL(q.analysis,'') = '';

-- ---------------------------------------------------------------------------
-- C08  统计分析（非校验，用于核对文档声称的分布：60 题 / 216 选项 / 36-12-12）
-- ---------------------------------------------------------------------------
SELECT q.question_type,
       CASE q.question_type WHEN 1 THEN '单选' WHEN 2 THEN '多选' ELSE '判断' END AS type_name,
       COUNT(*) AS q_cnt
FROM question q
GROUP BY q.question_type;

SELECT (SELECT COUNT(*) FROM question)        AS questions,
       (SELECT COUNT(*) FROM question_option) AS options,
       (SELECT COUNT(*) FROM level_question)  AS level_question_rows,
       (SELECT COUNT(*) FROM knowledge_point) AS knowledge_cnt,
       (SELECT COUNT(*) FROM source_material) AS source_cnt;
-- （注：内容由AI生成）
