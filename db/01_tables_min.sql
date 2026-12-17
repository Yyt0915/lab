-- =====================================================================
-- rsp_platform 建表脚本（人员3 自建版）
-- 说明：人员2 的 db 脚本包未交付，本脚本按 RSP-DB-002 的字段定义重建
--       人员3 负责的 19 张表，字段名与实体、接口契约一致。
-- 执行：mysql -uroot -p --default-character-set=utf8mb4 < 01_tables_min.sql
-- =====================================================================

CREATE DATABASE IF NOT EXISTS rsp_platform
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE rsp_platform;
SET NAMES utf8mb4;

-- ---------------------------------------------------------------------
-- 1. 用户与权限
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS class_group (
    class_id    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '班级标识',
    class_name  VARCHAR(100)    NOT NULL                COMMENT '班级名称',
    college     VARCHAR(100)    NULL                    COMMENT '所属学院',
    grade       SMALLINT        NULL                    COMMENT '年级',
    teacher_id  BIGINT UNSIGNED NULL                    COMMENT '班主任',
    status      TINYINT         NOT NULL DEFAULT 0      COMMENT '0 正常 1 停用',
    PRIMARY KEY (class_id),
    UNIQUE KEY uk_class_name (class_name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '班级';

CREATE TABLE IF NOT EXISTS `user` (
    user_id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '用户标识',
    username         VARCHAR(50)     NOT NULL                COMMENT '登录名',
    password_hash    VARCHAR(255)    NOT NULL                COMMENT 'bcrypt 哈希',
    nickname         VARCHAR(50)     NOT NULL                COMMENT '昵称',
    real_name        VARCHAR(50)     NULL                    COMMENT '真实姓名',
    avatar_asset_id  BIGINT UNSIGNED NULL                    COMMENT '头像素材',
    class_id         BIGINT UNSIGNED NULL                    COMMENT '所属班级',
    status           TINYINT         NOT NULL DEFAULT 0      COMMENT '0 正常 1 禁用 2 注销',
    login_fail_count SMALLINT        NOT NULL DEFAULT 0      COMMENT '连续登录失败次数',
    lock_until       DATETIME        NULL                    COMMENT '锁定截止时间',
    last_login_at    DATETIME        NULL                    COMMENT '最后登录时间',
    last_login_ip    VARBINARY(16)   NULL                    COMMENT '最后登录 IP',
    created_at       DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at       DATETIME        NULL ON UPDATE CURRENT_TIMESTAMP   COMMENT '更新时间',
    PRIMARY KEY (user_id),
    UNIQUE KEY uk_user_username (username),
    KEY idx_user_class (class_id),
    KEY idx_user_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户';

CREATE TABLE IF NOT EXISTS role (
    role_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '角色标识',
    role_code   VARCHAR(32)     NOT NULL                COMMENT 'GUEST/PLAYER/CONTENT_ADMIN/SYS_ADMIN',
    role_name   VARCHAR(50)     NOT NULL                COMMENT '角色名称',
    description VARCHAR(255)    NULL                    COMMENT '角色说明',
    is_builtin  TINYINT(1)      NOT NULL DEFAULT 1      COMMENT '内置角色不可删',
    status      TINYINT         NOT NULL DEFAULT 0      COMMENT '0 正常 1 停用',
    PRIMARY KEY (role_id),
    UNIQUE KEY uk_role_code (role_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色';

CREATE TABLE IF NOT EXISTS permission (
    permission_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '权限标识',
    perm_code     VARCHAR(64)     NOT NULL                COMMENT '权限编码',
    perm_name     VARCHAR(50)     NOT NULL                COMMENT '权限名称',
    module_code   VARCHAR(8)      NOT NULL                COMMENT '所属模块',
    data_scope    TINYINT         NOT NULL DEFAULT 3      COMMENT '1 全部 2 本班 3 本人 4 公开',
    description   VARCHAR(255)    NULL                    COMMENT '权限说明',
    PRIMARY KEY (permission_id),
    UNIQUE KEY uk_perm_code (perm_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '权限';

CREATE TABLE IF NOT EXISTS user_role (
    user_id    BIGINT UNSIGNED NOT NULL COMMENT '用户',
    role_id    BIGINT UNSIGNED NOT NULL COMMENT '角色',
    granted_by BIGINT UNSIGNED NULL     COMMENT '授权人',
    granted_at DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',
    PRIMARY KEY (user_id, role_id),
    KEY idx_user_role_role (role_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户角色';

CREATE TABLE IF NOT EXISTS role_permission (
    role_id       BIGINT UNSIGNED NOT NULL COMMENT '角色',
    permission_id BIGINT UNSIGNED NOT NULL COMMENT '权限',
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授予时间',
    PRIMARY KEY (role_id, permission_id),
    KEY idx_role_perm_perm (permission_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '角色权限';

CREATE TABLE IF NOT EXISTS audit_log (
    audit_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '日志标识',
    user_id      BIGINT UNSIGNED NULL     COMMENT '操作人',
    action       VARCHAR(64)     NOT NULL COMMENT '动作',
    object_type  VARCHAR(32)     NULL     COMMENT '对象类型',
    object_id    BIGINT UNSIGNED NULL     COMMENT '对象标识',
    before_value TEXT            NULL     COMMENT '修改前',
    after_value  TEXT            NULL     COMMENT '修改后',
    ip           VARCHAR(64)     NULL     COMMENT '来源 IP',
    created_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '时间',
    PRIMARY KEY (audit_id),
    KEY idx_audit_user_time (user_id, created_at),
    KEY idx_audit_object (object_type, object_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '审计日志';

-- ---------------------------------------------------------------------
-- 2. 内容与题库
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS media_asset (
    asset_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '素材标识',
    asset_type     TINYINT         NOT NULL                COMMENT '1 图片 2 音频 3 视频 4 文档',
    file_name      VARCHAR(200)    NOT NULL                COMMENT '原始文件名',
    file_url       VARCHAR(500)    NOT NULL                COMMENT '访问地址',
    mime_type      VARCHAR(100)    NULL                    COMMENT 'MIME 类型',
    file_size      BIGINT          NULL                    COMMENT '字节数',
    copyright_note VARCHAR(255)    NULL                    COMMENT '版权说明',
    storage_type   TINYINT         NOT NULL DEFAULT 1      COMMENT '1 本地 2 对象存储',
    uploader_id    BIGINT UNSIGNED NULL                    COMMENT '上传人',
    status         TINYINT         NOT NULL DEFAULT 0      COMMENT '0 正常 1 停用',
    created_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (asset_id),
    KEY idx_media_type (asset_type, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '素材';

CREATE TABLE IF NOT EXISTS story (
    story_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '故事标识',
    title          VARCHAR(100)    NOT NULL                COMMENT '标题',
    subtitle       VARCHAR(200)    NULL                    COMMENT '副标题',
    summary        VARCHAR(1000)   NULL                    COMMENT '简介',
    era            VARCHAR(50)     NULL                    COMMENT '历史时期',
    cover_asset_id BIGINT UNSIGNED NULL                    COMMENT '封面素材',
    sort_no        INT             NOT NULL DEFAULT 0      COMMENT '排序号',
    publish_status TINYINT         NOT NULL DEFAULT 0      COMMENT '0 草稿 1 待审 2 已发布 3 已下架',
    published_at   DATETIME        NULL                    COMMENT '首次发布时间',
    is_deleted     TINYINT(1)      NOT NULL DEFAULT 0      COMMENT '软删除',
    deleted_at     DATETIME        NULL                    COMMENT '删除时间',
    version        INT             NOT NULL DEFAULT 1      COMMENT '乐观锁',
    created_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME        NULL ON UPDATE CURRENT_TIMESTAMP   COMMENT '更新时间',
    PRIMARY KEY (story_id),
    KEY idx_story_status (publish_status, sort_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '故事';

CREATE TABLE IF NOT EXISTS chapter (
    chapter_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '章节标识',
    story_id       BIGINT UNSIGNED NOT NULL                COMMENT '所属故事',
    title          VARCHAR(100)    NOT NULL                COMMENT '标题',
    summary        VARCHAR(1000)   NULL                    COMMENT '导读',
    scene_asset_id BIGINT UNSIGNED NULL                    COMMENT '场景素材',
    unlock_mode    TINYINT         NOT NULL DEFAULT 0      COMMENT '0 顺序 1 定时 2 教师手动',
    unlock_time    DATETIME        NULL                    COMMENT '定时开放时间',
    sort_no        INT             NOT NULL DEFAULT 0      COMMENT '章节序号',
    status         TINYINT         NOT NULL DEFAULT 0      COMMENT '0 草稿 1 已发布 2 已下架',
    is_deleted     TINYINT(1)      NOT NULL DEFAULT 0      COMMENT '软删除',
    deleted_at     DATETIME        NULL                    COMMENT '删除时间',
    version        INT             NOT NULL DEFAULT 1      COMMENT '乐观锁',
    created_at     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at     DATETIME        NULL ON UPDATE CURRENT_TIMESTAMP   COMMENT '更新时间',
    PRIMARY KEY (chapter_id),
    KEY idx_chapter_story (story_id, sort_no),
    UNIQUE KEY uk_chapter_story_sort (story_id, sort_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '章节';

CREATE TABLE IF NOT EXISTS level (
    level_id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '关卡标识',
    chapter_id          BIGINT UNSIGNED NOT NULL                COMMENT '所属章节',
    title               VARCHAR(100)    NOT NULL                COMMENT '标题',
    intro               VARCHAR(1000)   NULL                    COMMENT '剧情导入',
    cover_asset_id      BIGINT UNSIGNED NULL                    COMMENT '封面素材',
    question_count      TINYINT         NOT NULL DEFAULT 5      COMMENT '题目数',
    time_limit_sec      INT             NOT NULL DEFAULT 600    COMMENT '限时（秒）',
    pass_score          DECIMAL(5,2)    NOT NULL DEFAULT 60.00  COMMENT '通关线',
    max_attempt_per_day TINYINT         NOT NULL DEFAULT 3      COMMENT '每日次数',
    star_rule           JSON            NOT NULL                COMMENT '星级阈值',
    random_question     TINYINT(1)      NOT NULL DEFAULT 0      COMMENT '题目随机',
    random_option       TINYINT(1)      NOT NULL DEFAULT 0      COMMENT '选项随机',
    sort_no             INT             NOT NULL DEFAULT 0      COMMENT '关卡序号',
    status              TINYINT         NOT NULL DEFAULT 0      COMMENT '0 草稿 1 已发布 2 已下架',
    is_deleted          TINYINT(1)      NOT NULL DEFAULT 0      COMMENT '软删除',
    version             INT             NOT NULL DEFAULT 1      COMMENT '乐观锁',
    created_at          DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at          DATETIME        NULL ON UPDATE CURRENT_TIMESTAMP   COMMENT '更新时间',
    PRIMARY KEY (level_id),
    KEY idx_level_chapter (chapter_id, sort_no),
    UNIQUE KEY uk_level_chapter_sort (chapter_id, sort_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '关卡';

CREATE TABLE IF NOT EXISTS question (
    question_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '题目标识',
    question_type   TINYINT         NOT NULL                COMMENT '1 单选 2 多选 3 判断',
    stem            VARCHAR(2000)   NOT NULL                COMMENT '题干',
    stem_asset_id   BIGINT UNSIGNED NULL                    COMMENT '题干配图',
    difficulty      TINYINT         NOT NULL DEFAULT 1      COMMENT '1—3',
    analysis        VARCHAR(2000)   NULL                    COMMENT '解析',
    current_version INT             NOT NULL DEFAULT 1      COMMENT '当前版本',
    status          TINYINT         NOT NULL DEFAULT 0      COMMENT '0 草稿 1 启用 2 下架 9 已删除',
    created_by      BIGINT UNSIGNED NULL                    COMMENT '创建人',
    is_deleted      TINYINT(1)      NOT NULL DEFAULT 0      COMMENT '软删除',
    version         INT             NOT NULL DEFAULT 1      COMMENT '乐观锁',
    created_at      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at      DATETIME        NULL ON UPDATE CURRENT_TIMESTAMP   COMMENT '更新时间',
    PRIMARY KEY (question_id),
    KEY idx_question_type (question_type, difficulty),
    KEY idx_question_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '题目';

CREATE TABLE IF NOT EXISTS question_version (
    question_id   BIGINT UNSIGNED NOT NULL COMMENT '题目',
    version       INT             NOT NULL COMMENT '版本号',
    stem          VARCHAR(2000)   NOT NULL COMMENT '题干快照',
    options_json  JSON            NOT NULL COMMENT '选项快照',
    answer_json   JSON            NOT NULL COMMENT '答案快照',
    analysis      VARCHAR(2000)   NULL     COMMENT '解析快照',
    difficulty    TINYINT         NOT NULL COMMENT '难度快照',
    created_by    BIGINT UNSIGNED NULL     COMMENT '修改人',
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '生成时间',
    PRIMARY KEY (question_id, version)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '题目版本';

CREATE TABLE IF NOT EXISTS question_option (
    option_id   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '选项标识',
    question_id BIGINT UNSIGNED NOT NULL                COMMENT '所属题目',
    option_key  CHAR(1)         NOT NULL                COMMENT 'A—F',
    content     VARCHAR(500)    NOT NULL                COMMENT '选项内容',
    is_correct  TINYINT(1)      NOT NULL DEFAULT 0      COMMENT '是否正确',
    sort_no     TINYINT         NOT NULL DEFAULT 0      COMMENT '展示顺序',
    PRIMARY KEY (option_id),
    UNIQUE KEY uk_option_question_key (question_id, option_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '选项';

CREATE TABLE IF NOT EXISTS knowledge_point (
    knowledge_id   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '知识点标识',
    knowledge_name VARCHAR(100)    NOT NULL                COMMENT '名称',
    chapter_id     BIGINT UNSIGNED NOT NULL                COMMENT '所属章节',
    description    VARCHAR(500)    NULL                    COMMENT '释义',
    keywords       VARCHAR(200)    NULL                    COMMENT '关键词',
    sort_no        INT             NOT NULL DEFAULT 0      COMMENT '章节内顺序',
    PRIMARY KEY (knowledge_id),
    UNIQUE KEY uk_knowledge_name (knowledge_name),
    KEY idx_knowledge_chapter (chapter_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '知识点';

CREATE TABLE IF NOT EXISTS source_material (
    source_id    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '来源标识',
    title        VARCHAR(200)    NOT NULL                COMMENT '书名/文章名',
    author       VARCHAR(100)    NULL                    COMMENT '作者',
    publisher    VARCHAR(100)    NULL                    COMMENT '出版社',
    publish_year SMALLINT        NULL                    COMMENT '出版年份',
    source_type  TINYINT         NOT NULL DEFAULT 1      COMMENT '1 著作 2 文献 3 纪念馆 4 网站 5 口述',
    url          VARCHAR(500)    NULL                    COMMENT '链接',
    page_ref     VARCHAR(50)     NULL                    COMMENT '页码定位',
    verified     TINYINT(1)      NOT NULL DEFAULT 0      COMMENT '是否核验',
    verified_by  BIGINT UNSIGNED NULL                    COMMENT '核验人',
    PRIMARY KEY (source_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '史料来源';

CREATE TABLE IF NOT EXISTS question_knowledge (
    question_id  BIGINT UNSIGNED NOT NULL COMMENT '题目',
    knowledge_id BIGINT UNSIGNED NOT NULL COMMENT '知识点',
    weight       DECIMAL(3,2)    NOT NULL DEFAULT 1.00 COMMENT '权重',
    is_primary   TINYINT(1)      NOT NULL DEFAULT 0    COMMENT '主知识点',
    PRIMARY KEY (question_id, knowledge_id),
    KEY idx_qk_knowledge (knowledge_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '题目知识点';

CREATE TABLE IF NOT EXISTS question_source (
    question_id BIGINT UNSIGNED NOT NULL COMMENT '题目',
    source_id   BIGINT UNSIGNED NOT NULL COMMENT '史料',
    quote       VARCHAR(1000)   NULL     COMMENT '引用原文',
    is_primary  TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '主来源',
    PRIMARY KEY (question_id, source_id),
    KEY idx_qs_source (source_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '题目史料';

CREATE TABLE IF NOT EXISTS level_question (
    level_id         BIGINT UNSIGNED NOT NULL COMMENT '关卡',
    question_id      BIGINT UNSIGNED NOT NULL COMMENT '题目',
    seq              TINYINT         NOT NULL COMMENT '题序',
    score            DECIMAL(5,2)    NOT NULL DEFAULT 20.00 COMMENT '分值',
    question_version INT             NOT NULL COMMENT '配置时的题目版本',
    PRIMARY KEY (level_id, question_id),
    UNIQUE KEY uk_level_seq (level_id, seq),
    KEY idx_lq_question (question_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '关卡题目';

-- ---------------------------------------------------------------------
-- 3. 答题、积分与治理（人员4 域，按 RSP-DB-002 补建，供联调与演示）
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS attempt (
    attempt_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '尝试标识',
    user_id          BIGINT UNSIGNED NOT NULL COMMENT '答题用户',
    level_id         BIGINT UNSIGNED NOT NULL COMMENT '关卡',
    attempt_seq      SMALLINT        NOT NULL COMMENT '第几次尝试',
    attempt_date     DATE            NOT NULL COMMENT '业务日',
    retry_no         TINYINT         NOT NULL COMMENT '当日第几次',
    status           TINYINT         NOT NULL DEFAULT 0 COMMENT '0 进行中 1 已提交 2 超时 3 作废',
    start_time       DATETIME        NOT NULL COMMENT '开始时间',
    submit_time      DATETIME        NULL COMMENT '提交时间',
    duration_sec     INT             NULL COMMENT '用时秒',
    score            DECIMAL(5,2)    NULL COMMENT '得分',
    stars            TINYINT         NULL COMMENT '星级',
    correct_count    TINYINT         NULL COMMENT '答对数',
    total_count      TINYINT         NULL COMMENT '总题数',
    idempotency_key  CHAR(36)        NOT NULL COMMENT '幂等键',
    switch_count     SMALLINT        NOT NULL DEFAULT 0 COMMENT '切屏次数',
    client_ip        VARCHAR(64)     NULL COMMENT '客户端 IP',
    abnormal_flag    TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '异常标记',
    PRIMARY KEY (attempt_id),
    UNIQUE KEY uk_attempt_idem (idempotency_key),
    UNIQUE KEY uk_attempt_day (user_id, level_id, attempt_date, retry_no),
    KEY idx_attempt_user_level (user_id, level_id, start_time),
    KEY idx_attempt_status_start (status, start_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '答题尝试';

CREATE TABLE IF NOT EXISTS attempt_question (
    attempt_question_id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '尝试题目',
    attempt_id          BIGINT UNSIGNED NOT NULL COMMENT '尝试',
    question_id         BIGINT UNSIGNED NOT NULL COMMENT '题目',
    question_version    INT             NOT NULL COMMENT '题目版本',
    seq                 TINYINT         NOT NULL COMMENT '题序',
    score               DECIMAL(5,2)    NOT NULL COMMENT '分值',
    option_order        JSON            NULL COMMENT '选项顺序',
    started_at          DATETIME        NULL COMMENT '进入时间',
    PRIMARY KEY (attempt_question_id),
    UNIQUE KEY uk_aq_attempt_seq (attempt_id, seq),
    UNIQUE KEY uk_aq_attempt_question (attempt_id, question_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '尝试题目';

CREATE TABLE IF NOT EXISTS answer_record (
    answer_id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '答题记录',
    attempt_question_id BIGINT UNSIGNED NOT NULL COMMENT '尝试题目',
    question_id         BIGINT UNSIGNED NOT NULL COMMENT '题目',
    answer_content      VARCHAR(500)    NULL COMMENT '作答内容',
    is_correct          TINYINT(1)      NOT NULL DEFAULT 0 COMMENT '是否正确',
    score_got           DECIMAL(5,2)    NOT NULL DEFAULT 0 COMMENT '得分',
    time_spent          INT             NULL COMMENT '用时秒',
    answered_at         DATETIME        NOT NULL COMMENT '作答时间',
    changed_count       SMALLINT        NOT NULL DEFAULT 0 COMMENT '覆盖次数',
    PRIMARY KEY (answer_id),
    UNIQUE KEY uk_answer_aq (attempt_question_id),
    KEY idx_answer_question (question_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '答题记录';

CREATE TABLE IF NOT EXISTS level_progress (
    progress_id     BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '进度标识',
    user_id         BIGINT UNSIGNED NOT NULL COMMENT '用户',
    level_id        BIGINT UNSIGNED NOT NULL COMMENT '关卡',
    status          TINYINT         NOT NULL DEFAULT 0 COMMENT '0 未解锁 1 已解锁 2 进行中 3 已通过 4 未通过',
    best_score      DECIMAL(5,2)    NOT NULL DEFAULT 0 COMMENT '最高分',
    best_stars      TINYINT         NOT NULL DEFAULT 0 COMMENT '最高星级',
    pass_count      SMALLINT        NOT NULL DEFAULT 0 COMMENT '通过次数',
    last_attempt_id BIGINT UNSIGNED NULL COMMENT '最近尝试',
    unlock_type     TINYINT         NOT NULL DEFAULT 0 COMMENT '0 自动 1 教师手动',
    unlocked_at     DATETIME        NULL COMMENT '解锁时间',
    first_passed_at DATETIME        NULL COMMENT '首次通过时间',
    PRIMARY KEY (progress_id),
    UNIQUE KEY uk_progress_user_level (user_id, level_id),
    KEY idx_progress_level (level_id, status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '关卡进度';

CREATE TABLE IF NOT EXISTS point_account (
    account_id   BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '账户',
    user_id      BIGINT UNSIGNED NOT NULL COMMENT '用户',
    balance      INT             NOT NULL DEFAULT 0 COMMENT '余额',
    total_earned INT             NOT NULL DEFAULT 0 COMMENT '累计获得',
    total_spent  INT             NOT NULL DEFAULT 0 COMMENT '累计消耗',
    version      INT             NOT NULL DEFAULT 0 COMMENT '乐观锁',
    PRIMARY KEY (account_id),
    UNIQUE KEY uk_account_user (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '积分账户';

CREATE TABLE IF NOT EXISTS point_transaction (
    txn_id        BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '流水',
    txn_no        CHAR(32)        NOT NULL COMMENT '流水号',
    user_id       BIGINT UNSIGNED NOT NULL COMMENT '用户',
    attempt_id    BIGINT UNSIGNED NULL COMMENT '关联尝试',
    biz_type      TINYINT         NOT NULL COMMENT '1 得分 2 首通 3 时间奖励 4 补偿 5 徽章 6 调整 7 扣减',
    points        INT             NOT NULL COMMENT '变动值',
    balance_after INT             NOT NULL COMMENT '变动后余额',
    txn_date      DATE            NOT NULL COMMENT '业务日',
    remark        VARCHAR(255)    NULL COMMENT '备注',
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发生时间',
    PRIMARY KEY (txn_id),
    UNIQUE KEY uk_txn_no (txn_no),
    KEY idx_txn_user_date (user_id, txn_date)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '积分流水';

CREATE TABLE IF NOT EXISTS badge (
    badge_id      BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '徽章',
    badge_code    VARCHAR(32)     NOT NULL COMMENT '编码',
    badge_name    VARCHAR(50)     NOT NULL COMMENT '名称',
    rule_type     TINYINT         NOT NULL COMMENT '1 首通 2 满分 3 章节通关 4 连续 5 累计积分',
    rule_value    VARCHAR(100)    NULL COMMENT '规则参数',
    icon_asset_id BIGINT UNSIGNED NULL COMMENT '图标',
    description   VARCHAR(255)    NULL COMMENT '说明',
    status        TINYINT         NOT NULL DEFAULT 0 COMMENT '0 启用 1 停用',
    PRIMARY KEY (badge_id),
    UNIQUE KEY uk_badge_code (badge_code)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '徽章';

CREATE TABLE IF NOT EXISTS user_badge (
    user_id    BIGINT UNSIGNED NOT NULL COMMENT '用户',
    badge_id   BIGINT UNSIGNED NOT NULL COMMENT '徽章',
    achieved_at DATETIME       NOT NULL COMMENT '获得时间',
    attempt_id BIGINT UNSIGNED NULL COMMENT '触发尝试',
    PRIMARY KEY (user_id, badge_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户徽章';

CREATE TABLE IF NOT EXISTS leaderboard_week (
    id           BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '快照行',
    week_no      CHAR(7)         NOT NULL COMMENT 'ISO 周',
    user_id      BIGINT UNSIGNED NOT NULL COMMENT '用户',
    total_points INT             NOT NULL COMMENT '当周积分',
    correct_rate DECIMAL(5,2)    NOT NULL COMMENT '正确率',
    avg_duration INT             NOT NULL COMMENT '平均用时',
    rank_no      INT             NOT NULL COMMENT '名次',
    snapshot_at  DATETIME        NOT NULL COMMENT '快照时间',
    PRIMARY KEY (id),
    KEY idx_lb_week_rank (week_no, rank_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '周榜快照';

CREATE TABLE IF NOT EXISTS content_review (
    review_id       BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '审核',
    content_type    TINYINT         NOT NULL COMMENT '1 故事 2 章节 3 关卡 4 题目',
    content_id      BIGINT UNSIGNED NOT NULL COMMENT '对象',
    content_version INT             NOT NULL COMMENT '版本',
    reviewer_id     BIGINT UNSIGNED NOT NULL COMMENT '审核人',
    result          TINYINT         NOT NULL COMMENT '1 通过 2 驳回',
    comment         VARCHAR(500)    NULL COMMENT '意见',
    reviewed_at     DATETIME        NOT NULL COMMENT '时间',
    PRIMARY KEY (review_id),
    KEY idx_review_content (content_type, content_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '内容审核';

CREATE TABLE IF NOT EXISTS notice (
    notice_id    BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '公告',
    title        VARCHAR(200)    NOT NULL COMMENT '标题',
    content      TEXT            NOT NULL COMMENT '正文',
    publisher_id BIGINT UNSIGNED NOT NULL COMMENT '发布人',
    publish_at   DATETIME        NULL COMMENT '发布时间',
    status       TINYINT         NOT NULL DEFAULT 0 COMMENT '0 草稿 1 已发布 2 撤回',
    PRIMARY KEY (notice_id),
    KEY idx_notice_status (status, publish_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '公告';

CREATE TABLE IF NOT EXISTS sys_config (
    config_key   VARCHAR(64)  NOT NULL COMMENT '参数键',
    config_value VARCHAR(500) NOT NULL COMMENT '参数值',
    value_type   TINYINT      NOT NULL DEFAULT 1 COMMENT '1 字符串 2 整数 3 JSON 4 布尔',
    description  VARCHAR(255) NULL COMMENT '说明',
    updated_by   BIGINT UNSIGNED NULL COMMENT '修改人',
    updated_at   DATETIME     NULL COMMENT '修改时间',
    PRIMARY KEY (config_key)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '系统参数';
