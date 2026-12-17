-- ============================================================================
-- Q03  数据一致性与残留体检（只读，直接跑）
-- 只读校验脚本
-- 说明：初始化数据后大部分查询应返回 0 行；联调后每次跑一遍，即可定位写坏数据的环节。
-- ============================================================================
USE rsp_platform;

-- 动态读取日上限，不硬编码
SET @p_daily := (SELECT CAST(config_value AS UNSIGNED) FROM sys_config WHERE config_key = 'point.daily_limit');

-- ---------------------------------------------------------------------------
-- D01  积分对账：流水合计 ≠ 账户余额
-- ---------------------------------------------------------------------------
SELECT 'D01 流水合计与账户余额不一致' AS issue,
       pa.user_id, pa.balance,
       IFNULL(SUM(pt.points), 0) AS txn_sum,
       pa.balance - IFNULL(SUM(pt.points), 0) AS diff
FROM point_account pa
LEFT JOIN point_transaction pt ON pt.user_id = pa.user_id
GROUP BY pa.user_id, pa.balance
HAVING pa.balance <> IFNULL(SUM(pt.points), 0);

-- ---------------------------------------------------------------------------
-- D02  累计收支与 total_earned / total_spent 不一致
-- ---------------------------------------------------------------------------
SELECT 'D02 累计收支不符' AS issue,
       pa.user_id, pa.total_earned, pa.total_spent,
       IFNULL(SUM(CASE WHEN pt.points > 0 THEN pt.points ELSE 0 END), 0)  AS earn_sum,
       IFNULL(SUM(CASE WHEN pt.points < 0 THEN -pt.points ELSE 0 END), 0) AS spend_sum
FROM point_account pa
LEFT JOIN point_transaction pt ON pt.user_id = pa.user_id
GROUP BY pa.user_id, pa.total_earned, pa.total_spent
HAVING pa.total_earned <> IFNULL(SUM(CASE WHEN pt.points > 0 THEN pt.points ELSE 0 END), 0)
    OR pa.total_spent  <> IFNULL(SUM(CASE WHEN pt.points < 0 THEN -pt.points ELSE 0 END), 0);

-- ---------------------------------------------------------------------------
-- D03  balance_after 链式校验：按 txn_id 顺序累计应等于 balance_after
--      对不上说明事务内有并发写或漏算
-- ---------------------------------------------------------------------------
SELECT 'D03 balance_after 与累计合计不符' AS issue,
       user_id, txn_id, biz_type, points,
       cum AS expect_balance_after, balance_after AS actual_balance_after
FROM (
    SELECT pt.user_id, pt.txn_id, pt.biz_type, pt.points, pt.balance_after,
           SUM(pt.points) OVER (PARTITION BY pt.user_id ORDER BY pt.txn_id
                                ROWS BETWEEN UNBOUNDED PRECEDING AND CURRENT ROW) AS cum
    FROM point_transaction pt
) t
WHERE cum <> balance_after;

-- ---------------------------------------------------------------------------
-- D04  单日单用户入账超过 point.daily_limit
-- ---------------------------------------------------------------------------
SELECT 'D04 单日积分超过上限' AS issue,
       pt.user_id, pt.txn_date,
       SUM(CASE WHEN pt.points > 0 THEN pt.points ELSE 0 END) AS earned,
       @p_daily AS daily_limit
FROM point_transaction pt
GROUP BY pt.user_id, pt.txn_date
HAVING SUM(CASE WHEN pt.points > 0 THEN pt.points ELSE 0 END) > @p_daily;

-- ---------------------------------------------------------------------------
-- D05  增量入账口径被破坏：biz_type=1（答题得分）出现负值或超过 100+奖励
-- ---------------------------------------------------------------------------
SELECT 'D05 得分流水数值异常' AS issue,
       txn_id, user_id, attempt_id, biz_type, points, remark
FROM point_transaction
WHERE (biz_type = 1 AND (points < 0 OR points > 100 + 10 + 20))
   OR (biz_type <> 1 AND points = 0);

-- ---------------------------------------------------------------------------
-- D06  txn_no 幂等键格式：应为 “attempt_id-biz_type”
--      【已知缺陷】biz_type=4（跨次补偿）若同一 attempt 多发一次，唯一键 uk_txn_no 会冲突，
--      需在服务端拼上序号（attempt_id-4-1 / -4-2）。这条查询用于发现重复。
-- ---------------------------------------------------------------------------
SELECT 'D06 txn_no 重复或格式异常' AS issue,
       txn_no, COUNT(*) AS cnt
FROM point_transaction
GROUP BY txn_no
HAVING COUNT(*) > 1;

SELECT 'D06b txn_no 不符合 attempt-biz 格式' AS issue,
       txn_id, txn_no, biz_type
FROM point_transaction
WHERE txn_no NOT LIKE '%-%'
   OR CAST(SUBSTRING_INDEX(txn_no, '-', 1) AS UNSIGNED) <> attempt_id;

-- ---------------------------------------------------------------------------
-- D07  唯一性：同一 user × level 只能有一条进度
-- ---------------------------------------------------------------------------
SELECT 'D07 关卡进度重复' AS issue,
       user_id, level_id, COUNT(*) AS cnt
FROM level_progress
GROUP BY user_id, level_id
HAVING COUNT(*) > 1;

-- ---------------------------------------------------------------------------
-- D08  进度自相矛盾：标为已通关但最佳分低于通关线 / 无首次通关时间
-- ---------------------------------------------------------------------------
SELECT 'D08 进度状态与分数不符' AS issue,
       lp.user_id, lp.level_id, lp.status, lp.best_score, lp.best_stars, lp.first_passed_at,
       l.pass_score
FROM level_progress lp
JOIN level l ON l.level_id = lp.level_id
WHERE (lp.status = 3 AND (IFNULL(lp.best_score, 0) < l.pass_score OR lp.first_passed_at IS NULL))
   OR (lp.status = 3 AND IFNULL(lp.best_stars, 0) = 0)
   OR (lp.status IN (1, 2) AND IFNULL(lp.best_score, 0) >= l.pass_score);

-- ---------------------------------------------------------------------------
-- D09  越级解锁：本章第 N 关已解锁，但第 N-1 关从未通关（章节手动解锁除外）
-- ---------------------------------------------------------------------------
SELECT 'D09 关卡越级解锁（非手动解锁）' AS issue,
       cur.user_id, cur.level_id AS unlocked_level, cur.status,
       prev.level_id AS prev_level, prev.status AS prev_status
FROM level_progress cur
JOIN level lc  ON lc.level_id  = cur.level_id
JOIN level lp2 ON lp2.chapter_id = lc.chapter_id AND lp2.sort_no = lc.sort_no - 1
JOIN level_progress prev ON prev.user_id = cur.user_id AND prev.level_id = lp2.level_id
WHERE cur.status <> 0
  AND prev.status <> 3
  AND lc.sort_no > 1;

-- ---------------------------------------------------------------------------
-- D10  超时挂起未收尾：status=0 且 开始时间 + 限时 已过（应被扫描任务置为 2）
--      超时扫描参数上线后，这条必须长期为 0 行
-- ---------------------------------------------------------------------------
SELECT 'D10 超时尝试未收尾' AS issue,
       a.attempt_id, a.user_id, a.level_id, a.status, a.start_time,
       l.time_limit_sec,
       TIMESTAMPDIFF(SECOND, a.start_time, UTC_TIMESTAMP()) AS elapsed_sec
FROM attempt a
JOIN level l ON l.level_id = a.level_id
WHERE a.status = 0
  AND TIMESTAMPDIFF(SECOND, a.start_time, UTC_TIMESTAMP()) > l.time_limit_sec;

-- ---------------------------------------------------------------------------
-- D11  结算不完整：status 已终态、有分数，却没有答题记录 / 题目数不等于 5
-- ---------------------------------------------------------------------------
SELECT 'D11 已结算但答题记录缺失' AS issue,
       a.attempt_id, a.status, a.score,
       (SELECT COUNT(*) FROM answer_record ar
        JOIN attempt_question aq ON aq.attempt_question_id = ar.attempt_question_id
        WHERE aq.attempt_id = a.attempt_id) AS answer_cnt
FROM attempt a
WHERE a.status IN (1, 2)
  AND IFNULL(a.score, 0) > 0
  AND (SELECT COUNT(*) FROM answer_record ar
       JOIN attempt_question aq ON aq.attempt_question_id = ar.attempt_question_id
       WHERE aq.attempt_id = a.attempt_id) = 0;

SELECT 'D11b 尝试题目数不等于关卡配置题数' AS issue,
       aq.attempt_id, COUNT(*) AS aq_cnt, l.question_count
FROM attempt_question aq
JOIN attempt a ON a.attempt_id = aq.attempt_id
JOIN level   l ON l.level_id   = a.level_id
GROUP BY aq.attempt_id, l.question_count
HAVING COUNT(*) <> l.question_count;

-- ---------------------------------------------------------------------------
-- D12  每日次数超发：同一天同一关 retry_no 超过 max_attempt_per_day
--      （uk_attempt_day 本应拦住，这条是验证唯一键真的建上了）
-- ---------------------------------------------------------------------------
SELECT 'D12 每日重试次数超发' AS issue,
       a.user_id, a.level_id, a.attempt_date, COUNT(*) AS cnt,
       MAX(l.max_attempt_per_day) AS limit_per_day
FROM attempt a
JOIN level l ON l.level_id = a.level_id
GROUP BY a.user_id, a.level_id, a.attempt_date
HAVING COUNT(*) > MAX(l.max_attempt_per_day);

-- ---------------------------------------------------------------------------
-- D13  越权风险：progress 指向的 last_attempt 不属于本人
-- ---------------------------------------------------------------------------
SELECT 'D13 进度引用了他人尝试' AS issue,
       lp.user_id AS progress_user, a.user_id AS attempt_user, lp.last_attempt_id
FROM level_progress lp
JOIN attempt a ON a.attempt_id = lp.last_attempt_id
WHERE a.user_id <> lp.user_id;

-- ---------------------------------------------------------------------------
-- D14  审计链路可用性（SELECT 应 0 行；UPDATE/DELETE 会被触发器拒绝，不必测写）
-- ---------------------------------------------------------------------------
SELECT 'D14 审计日志存在空主体记录' AS issue,
       audit_id, user_id, action, object_type
FROM audit_log
WHERE user_id IS NULL
   OR IFNULL(action, '') = '';
-- （注：内容由AI生成）
