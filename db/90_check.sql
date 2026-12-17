-- =====================================================================
-- 交付自检（人员2 阶段二 90_check.sql · 人员3 代建）
-- 只读脚本，全部返回预期值即通过
-- =====================================================================
USE rsp_platform;

-- 1. 对象数量：31 表 / 5 视图 / 2 触发器
SELECT '表数量' AS 检查项, COUNT(*) AS 实际值, 31 AS 预期值
FROM information_schema.tables WHERE table_schema = 'rsp_platform' AND table_type = 'BASE TABLE'
UNION ALL
SELECT '视图数量', COUNT(*), 5 FROM information_schema.views WHERE table_schema = 'rsp_platform'
UNION ALL
SELECT '触发器数量', COUNT(*), 2 FROM information_schema.triggers WHERE trigger_schema = 'rsp_platform';

-- 2. 数据量：60 题 / 216 选项 / 12 关 / 60 条关卡题目
SELECT '题目数' AS 检查项, COUNT(*) AS 实际值, 60 AS 预期值 FROM question
UNION ALL SELECT '选项数', COUNT(*), 216 FROM question_option
UNION ALL SELECT '关卡数', COUNT(*), 12 FROM level
UNION ALL SELECT '关卡题目数', COUNT(*), 60 FROM level_question
UNION ALL SELECT '知识点数', COUNT(*), 12 FROM knowledge_point
UNION ALL SELECT '史料数', COUNT(*), 6 FROM source_material
UNION ALL SELECT '账号数', COUNT(*), 4 FROM user
UNION ALL SELECT '系统参数数', COUNT(*), 12 FROM sys_config;

-- 3. 每关 5 题、合计 100 分
SELECT l.level_id, l.title, COUNT(*) AS 题数, SUM(lq.score) AS 总分
FROM level l JOIN level_question lq ON lq.level_id = l.level_id
GROUP BY l.level_id, l.title
HAVING COUNT(*) <> 5 OR SUM(lq.score) <> 100;

-- 4. 知识点题量分布（应为 5/3/7 后接 9 个 5）
SELECT kp.knowledge_name, COUNT(*) AS 题量
FROM question_knowledge qk JOIN knowledge_point kp ON kp.knowledge_id = qk.knowledge_id
GROUP BY kp.knowledge_id, kp.knowledge_name ORDER BY kp.knowledge_id;

-- 5. 密码哈希长度（应全部 60）
SELECT COUNT(*) AS 异常哈希数 FROM user WHERE LENGTH(password_hash) <> 60;
