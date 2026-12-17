-- 重置脚本：删掉全部表与视图，再执行 01_tables_min.sql、02_views.sql 重建
USE rsp_platform;
SET FOREIGN_KEY_CHECKS = 0;

DROP VIEW IF EXISTS v_leaderboard_total;
DROP VIEW IF EXISTS v_user_mastery;
DROP VIEW IF EXISTS v_wrong_question;
DROP VIEW IF EXISTS v_question_trace;
DROP VIEW IF EXISTS v_level_map;

DROP TABLE IF EXISTS sys_config;
DROP TABLE IF EXISTS notice;
DROP TABLE IF EXISTS content_review;
DROP TABLE IF EXISTS leaderboard_week;
DROP TABLE IF EXISTS user_badge;
DROP TABLE IF EXISTS badge;
DROP TABLE IF EXISTS point_transaction;
DROP TABLE IF EXISTS point_account;
DROP TABLE IF EXISTS level_progress;
DROP TABLE IF EXISTS answer_record;
DROP TABLE IF EXISTS attempt_question;
DROP TABLE IF EXISTS attempt;
DROP TABLE IF EXISTS level_question;
DROP TABLE IF EXISTS question_source;
DROP TABLE IF EXISTS question_knowledge;
DROP TABLE IF EXISTS question_version;
DROP TABLE IF EXISTS question_option;
DROP TABLE IF EXISTS question;
DROP TABLE IF EXISTS level;
DROP TABLE IF EXISTS chapter;
DROP TABLE IF EXISTS story;
DROP TABLE IF EXISTS media_asset;
DROP TABLE IF EXISTS audit_log;
DROP TABLE IF EXISTS user_role;
DROP TABLE IF EXISTS role_permission;
DROP TABLE IF EXISTS `user`;
DROP TABLE IF EXISTS permission;
DROP TABLE IF EXISTS role;
DROP TABLE IF EXISTS class_group;
DROP TABLE IF EXISTS knowledge_point;
DROP TABLE IF EXISTS source_material;

SET FOREIGN_KEY_CHECKS = 1;
