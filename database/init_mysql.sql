-- ============================================================
-- 唐师猫谱 - MySQL 8.0.12 数据库初始化脚本
-- 数据库: cat
-- 字符集: utf8mb4 / 排序规则: utf8mb4_0900_ai_ci
-- 
-- 设计原则:
--   id: 自增主键 (BIGINT), 适配 Java/MyBatis
--   cloud_id: 原 MongoDB _id (VARCHAR(24)), 唯一索引, 保持与旧系统兼容
--   字段名尽量与原云数据库保持一致, 仅做必要的类型转换
-- ============================================================

CREATE DATABASE IF NOT EXISTS `cat`
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE `cat`;

-- ============================================================
-- 1. cat - 猫猫信息表
-- ============================================================
CREATE TABLE IF NOT EXISTS `cat` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`      VARCHAR(24)  NOT NULL COMMENT '原 EMAS 云数据库 _id',
  `_no`           VARCHAR(30)  DEFAULT NULL COMMENT '猫猫编号 (如 c1, c2...)',
  `name`          VARCHAR(100) DEFAULT NULL COMMENT '猫猫名称',
  `nickname`      JSON         DEFAULT NULL COMMENT '昵称列表 (原数组)',
  `campus`        VARCHAR(50)  DEFAULT NULL COMMENT '所在校区',
  `area`          VARCHAR(50)  DEFAULT NULL COMMENT '所在区域',
  `birthday`      VARCHAR(20)  DEFAULT NULL COMMENT '生日 (yyyy-MM 或 完整日期)',
  `gender`        VARCHAR(10)  DEFAULT NULL COMMENT '性别 (公/母/未知)',
  `colour`        VARCHAR(30)  DEFAULT NULL COMMENT '毛色',
  `characteristics` TEXT       DEFAULT NULL COMMENT '性格及特点',
  `habit`         TEXT         DEFAULT NULL COMMENT '习性',
  `tutorial`      TEXT         DEFAULT NULL COMMENT '撸猫指南',
  `popularity`    INT          DEFAULT 0  COMMENT '人气值 (点击量)',
  `adopt`         TINYINT      DEFAULT 0  COMMENT '领养状态: 0=未领养, 1=已领养, 2=寻找领养中',
  `sterilized`    TINYINT(1)   DEFAULT 0  COMMENT '是否已绝育',
  `missing`       TINYINT(1)   DEFAULT 0  COMMENT '是否已失踪',
  `to_star`       TINYINT(1)   DEFAULT 0  COMMENT '是否返回喵星',
  `photo_count_best`   INT     DEFAULT 0  COMMENT '精选照片数',
  `photo_count_total`  INT     DEFAULT 0  COMMENT '照片总数',
  `follow_count`  INT          DEFAULT 0  COMMENT '关注人数',
  `relations`     JSON         DEFAULT NULL COMMENT '关系列表 (含 cat_id, type)',
  `rating`        JSON         DEFAULT NULL COMMENT '评分汇总 {count, scores, avgScore, avgScoreDisp}',
  `mpcode`        VARCHAR(500) DEFAULT NULL COMMENT '小程序码图片 URL',
  `mphoto`        DATETIME(3)  DEFAULT NULL COMMENT '最新照片时间',
  `mdate`         DATETIME(3)  DEFAULT NULL COMMENT '修改时间',
  `deleted`       TINYINT(1)   DEFAULT 0  COMMENT '是否已删除',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`),
  INDEX `idx_no` (`_no`),
  INDEX `idx_campus` (`campus`),
  INDEX `idx_adopt` (`adopt`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='猫猫信息表';


-- ============================================================
-- 2. user - 用户表
-- ============================================================
CREATE TABLE IF NOT EXISTS `user` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`      VARCHAR(24)  NOT NULL COMMENT '原 EMAS 云数据库 _id',
  `openid`        VARCHAR(100) NOT NULL COMMENT '微信 openid',
  `role`          INT          DEFAULT 0  COMMENT '角色: 0=普通用户, 1=特邀用户',
  `manager`       INT          DEFAULT 0  COMMENT '管理员等级: 0=非管理员, 99=超级管理员',
  `user_info`     JSON         DEFAULT NULL COMMENT '微信用户信息 {avatarUrl, nickName}',
  `follow_cats`   JSON         DEFAULT NULL COMMENT '关注的猫猫 cloud_id 列表',
  `mdate`         DATETIME(3)  DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`),
  UNIQUE INDEX `uk_openid` (`openid`),
  INDEX `idx_manager` (`manager`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='用户表';


-- ============================================================
-- 3. photo - 照片表
-- ============================================================
CREATE TABLE IF NOT EXISTS `photo` (
  `id`               BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`         VARCHAR(24)  NOT NULL COMMENT '原 EMAS 云数据库 _id',
  `cat_id`           VARCHAR(24)  DEFAULT NULL COMMENT '关联猫猫 cloud_id',
  `user_id`          VARCHAR(24)  DEFAULT NULL COMMENT '上传用户 cloud_id (user 表)',
  `_openid`          VARCHAR(100) DEFAULT NULL COMMENT '上传用户微信 openid',
  `photo_id`         VARCHAR(800) DEFAULT NULL COMMENT '原始照片 URL',
  `photo_compressed` VARCHAR(800) DEFAULT NULL COMMENT '压缩照片 URL',
  `photo_watermark`  VARCHAR(800) DEFAULT NULL COMMENT '水印照片 URL',
  `verified`         TINYINT(1)   DEFAULT 0  COMMENT '是否已审核',
  `best`             TINYINT(1)   DEFAULT 0  COMMENT '是否精选',
  `shooting_date`    VARCHAR(30)  DEFAULT NULL COMMENT '拍摄日期 (yyyy-MM 或 完整日期)',
  `photographer`     VARCHAR(100) DEFAULT NULL COMMENT '拍摄者',
  `manager`          VARCHAR(100) DEFAULT NULL COMMENT '审核管理员 openid',
  `like_count`       INT          DEFAULT 0  COMMENT '点赞数',
  `create_date`      DATETIME(3)  DEFAULT NULL COMMENT '创建时间',
  `mdate`            DATETIME(3)  DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`),
  INDEX `idx_cat_id` (`cat_id`),
  INDEX `idx_user_id` (`user_id`),
  INDEX `idx_verified` (`verified`),
  INDEX `idx_best` (`best`),
  INDEX `idx_like_count` (`like_count`),
  INDEX `idx_mdate` (`mdate`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='照片表';


-- ============================================================
-- 4. comment - 便利贴/评论表
-- ============================================================
CREATE TABLE IF NOT EXISTS `comment` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`      VARCHAR(24)  NOT NULL COMMENT '原 EMAS 云数据库 _id',
  `cat_id`        VARCHAR(24)  DEFAULT NULL COMMENT '关联猫猫 cloud_id',
  `user_openid`   VARCHAR(100) DEFAULT NULL COMMENT '用户微信 openid',
  `_openid`       VARCHAR(100) DEFAULT NULL COMMENT '用户微信 openid (冗余)',
  `content`       TEXT         DEFAULT NULL COMMENT '便利贴内容',
  `paper_color`   VARCHAR(20)  DEFAULT NULL COMMENT '便签颜色 (white/yellow/green/pink)',
  `need_verify`   TINYINT(1)   DEFAULT 1  COMMENT '是否需要审核',
  `deleted`       TINYINT(1)   DEFAULT 0  COMMENT '是否已删除',
  `create_date`   DATETIME(3)  DEFAULT NULL COMMENT '创建时间',
  `mdate`         DATETIME(3)  DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`),
  INDEX `idx_cat_id` (`cat_id`),
  INDEX `idx_user_openid` (`user_openid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='便利贴表';


-- ============================================================
-- 5. feedback - 反馈表
-- ============================================================
CREATE TABLE IF NOT EXISTS `feedback` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`      VARCHAR(24)  NOT NULL COMMENT '原 EMAS 云数据库 _id',
  `openid`        VARCHAR(100) DEFAULT NULL COMMENT '提交者 openid',
  `_openid`       VARCHAR(100) DEFAULT NULL COMMENT '提交者 openid (冗余)',
  `cat_id`        VARCHAR(24)  DEFAULT NULL COMMENT '关联猫猫 cloud_id',
  `open_date`     DATETIME(3)  DEFAULT NULL COMMENT '提交时间',
  `feedback_info` TEXT         DEFAULT NULL COMMENT '反馈内容',
  `contact_info`  VARCHAR(500) DEFAULT NULL COMMENT '联系方式',
  `dealed`        TINYINT(1)   DEFAULT 0  COMMENT '是否已处理',
  `reply_info`    TEXT         DEFAULT NULL COMMENT '回复内容',
  `reply_date`    DATETIME(3)  DEFAULT NULL COMMENT '回复时间',
  `deal_date`     DATETIME(3)  DEFAULT NULL COMMENT '处理时间',
  `repliable`     TINYINT(1)   DEFAULT 0  COMMENT '是否可回复 (用户是否订阅消息)',
  `create_date`   DATETIME(3)  DEFAULT NULL COMMENT '创建时间',
  `mdate`         DATETIME(3)  DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`),
  INDEX `idx_cat_id` (`cat_id`),
  INDEX `idx_dealed` (`dealed`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='反馈表';


-- ============================================================
-- 6. inter - 互动/点赞记录表
-- ============================================================
CREATE TABLE IF NOT EXISTS `inter` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`      VARCHAR(24)  NOT NULL COMMENT '原 EMAS 云数据库 _id',
  `type`          INT          DEFAULT NULL COMMENT '互动类型 (10000=点赞)',
  `uid`           VARCHAR(100) DEFAULT NULL COMMENT '用户 openid',
  `item_id`       VARCHAR(24)  DEFAULT NULL COMMENT '被互动对象 cloud_id (通常是 photo)',
  `_openid`       VARCHAR(100) DEFAULT NULL COMMENT '用户 openid (冗余)',
  `count`         INT          DEFAULT 1  COMMENT '互动计数',
  `create_date`   DATETIME(3)  DEFAULT NULL COMMENT '创建时间',
  `mdate`         DATETIME(3)  DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`),
  INDEX `idx_uid_type` (`uid`, `type`),
  INDEX `idx_item_id` (`item_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='互动记录表';


-- ============================================================
-- 7. badge - 徽章记录表 (用户拥有的徽章)
-- ============================================================
CREATE TABLE IF NOT EXISTS `badge` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`       VARCHAR(24)  NOT NULL COMMENT '原 EMAS 云数据库 _id',
  `badge_def_id`   VARCHAR(24)  DEFAULT NULL COMMENT '徽章定义 cloud_id',
  `_openid`        VARCHAR(100) DEFAULT NULL COMMENT '拥有者 openid',
  `cat_id`         VARCHAR(24)  DEFAULT NULL COMMENT '赠予目标猫猫 cloud_id',
  `acquire_time`   DATETIME(3)  DEFAULT NULL COMMENT '获取时间',
  `given_time`     DATETIME(3)  DEFAULT NULL COMMENT '赠予时间',
  `reason`         VARCHAR(50)  DEFAULT NULL COMMENT '获取原因 (checkIn/watchPictureAD/watchVideoAD)',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`),
  INDEX `idx_badge_def` (`badge_def_id`),
  INDEX `idx_openid` (`_openid`),
  INDEX `idx_cat_id` (`cat_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='徽章记录表';


-- ============================================================
-- 8. badge_def - 徽章定义表
-- ============================================================
CREATE TABLE IF NOT EXISTS `badge_def` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`      VARCHAR(24)  NOT NULL COMMENT '原 EMAS 云数据库 _id',
  `name`          VARCHAR(100) DEFAULT NULL COMMENT '徽章名称',
  `img`           VARCHAR(800) DEFAULT NULL COMMENT '徽章图片 URL',
  `desc`          TEXT         DEFAULT NULL COMMENT '徽章描述',
  `level`         VARCHAR(10)  DEFAULT NULL COMMENT '等级 (S/A/B/C)',
  `rank_desc`     VARCHAR(200) DEFAULT NULL COMMENT '排行榜描述',
  `_openid`       VARCHAR(100) DEFAULT NULL COMMENT '创建者 openid',
  `create_date`   DATETIME(3)  DEFAULT NULL COMMENT '创建时间',
  `mdate`         DATETIME(3)  DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`),
  INDEX `idx_level` (`level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='徽章定义表';


-- ============================================================
-- 9. badge_code - 徽章兑换码表 (当前为空)
-- ============================================================
CREATE TABLE IF NOT EXISTS `badge_code` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`      VARCHAR(24)  NOT NULL COMMENT '原 EMAS 云数据库 _id',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='徽章兑换码表';


-- ============================================================
-- 10. badge_rank - 徽章排行榜缓存表
-- ============================================================
CREATE TABLE IF NOT EXISTS `badge_rank` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`      VARCHAR(24)  NOT NULL COMMENT '原 EMAS 云数据库 _id',
  `rank_data`     JSON         DEFAULT NULL COMMENT '排行榜数据 rankV2 完整对象',
  `mdate`         DATETIME(3)  DEFAULT NULL COMMENT '生成时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`),
  INDEX `idx_mdate` (`mdate`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='徽章排行榜缓存表';


-- ============================================================
-- 11. photo_rank - 照片排行榜缓存表
-- ============================================================
CREATE TABLE IF NOT EXISTS `photo_rank` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`      VARCHAR(24)  NOT NULL COMMENT '原 EMAS 云数据库 _id',
  `stat`          JSON         DEFAULT NULL COMMENT '统计对象 {openid: {count: n}}',
  `mdate`         DATETIME(3)  DEFAULT NULL COMMENT '生成时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`),
  INDEX `idx_mdate` (`mdate`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='照片排行榜缓存表';


-- ============================================================
-- 12. rating - 评分表
-- ============================================================
CREATE TABLE IF NOT EXISTS `rating` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`      VARCHAR(24)  NOT NULL COMMENT '原 EMAS 云数据库 _id',
  `cat_id`        VARCHAR(24)  DEFAULT NULL COMMENT '猫猫 cloud_id',
  `_openid`       VARCHAR(100) DEFAULT NULL COMMENT '评分用户 openid',
  `r1`            DECIMAL(5,2) DEFAULT NULL COMMENT '猫德评分',
  `r2`            DECIMAL(5,2) DEFAULT NULL COMMENT '颜值评分',
  `r3`            DECIMAL(5,2) DEFAULT NULL COMMENT '社交评分',
  `r4`            DECIMAL(5,2) DEFAULT NULL COMMENT '干饭评分',
  `r5`            DECIMAL(5,2) DEFAULT NULL COMMENT '活力评分',
  `create_date`   DATETIME(3)  DEFAULT NULL COMMENT '创建时间',
  `mdate`         DATETIME(3)  DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`),
  INDEX `idx_cat_id` (`cat_id`),
  INDEX `idx_openid` (`_openid`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='评分表';


-- ============================================================
-- 13. reward - 赞赏/投喂记录表
-- ============================================================
CREATE TABLE IF NOT EXISTS `reward` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`      VARCHAR(24)  NOT NULL COMMENT '原 EMAS 云数据库 _id',
  `record_date`   DATETIME(3)  DEFAULT NULL COMMENT '记录月份',
  `records`       TEXT         DEFAULT NULL COMMENT '投喂记录 (用#分隔)',
  `_openid`       VARCHAR(100) DEFAULT NULL COMMENT '创建者 openid',
  `create_date`   DATETIME(3)  DEFAULT NULL COMMENT '创建时间',
  `mdate`         DATETIME(3)  DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='赞赏记录表';


-- ============================================================
-- 14. news - 公告/新闻表
-- ============================================================
CREATE TABLE IF NOT EXISTS `news` (
  `id`                     BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`               VARCHAR(24)  NOT NULL COMMENT '原 EMAS 云数据库 _id',
  `user_nickname`          VARCHAR(100) DEFAULT NULL COMMENT '发布者昵称',
  `title`                  VARCHAR(100) DEFAULT NULL COMMENT '标题',
  `main_content`           TEXT         DEFAULT NULL COMMENT '正文',
  `cover_path`             VARCHAR(800) DEFAULT NULL COMMENT '封面图片 URL',
  `cover_path_id`          VARCHAR(200) DEFAULT NULL COMMENT '封面图片 ID',
  `photos_path`            JSON         DEFAULT NULL COMMENT '图片列表',
  `photos_path_id`         JSON         DEFAULT NULL COMMENT '图片 ID 列表',
  `class`                  VARCHAR(50)  DEFAULT NULL COMMENT '分类 (领养/救助/活动/其他)',
  `set_news_modal`         TINYINT(1)   DEFAULT 0  COMMENT '是否设为弹窗公告',
  `_openid`                VARCHAR(100) DEFAULT NULL COMMENT '创建者 openid',
  `date`                   DATETIME(3)  DEFAULT NULL COMMENT '发布日期',
  `date_last_modify`       DATETIME(3)  DEFAULT NULL COMMENT '最后修改时间',
  `openid_last_modify`     VARCHAR(100) DEFAULT NULL COMMENT '最后修改者 openid',
  `user_nickname_last_modify` VARCHAR(100) DEFAULT NULL COMMENT '最后修改者昵称',
  `create_date`            DATETIME(3)  DEFAULT NULL COMMENT '创建时间',
  `mdate`                  DATETIME(3)  DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='公告表';


-- ============================================================
-- 15. science - 科普问答表
-- ============================================================
CREATE TABLE IF NOT EXISTS `science` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`      VARCHAR(100) NOT NULL COMMENT '原 EMAS 云数据库 _id (部分为 32 位 hex)',
  `cate`          VARCHAR(50)  DEFAULT NULL COMMENT '分类 (猫咪救助/撸猫指南/猫咪领养/猫咪喂养/猫咪健康)',
  `question`      VARCHAR(500) DEFAULT NULL COMMENT '问题',
  `answer`        TEXT         DEFAULT NULL COMMENT '答案',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='科普问答表';


-- ============================================================
-- 16. vaccine - 疫苗记录表
-- ============================================================
CREATE TABLE IF NOT EXISTS `vaccine` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `cloud_id`          VARCHAR(24)  NOT NULL COMMENT '原 EMAS 云数据库 _id',
  `cat_id`            VARCHAR(24)  DEFAULT NULL COMMENT '猫猫 cloud_id',
  `vaccine_type`      VARCHAR(100) DEFAULT NULL COMMENT '疫苗类型',
  `vaccine_date`      VARCHAR(20)  DEFAULT NULL COMMENT '接种日期 (yyyy-MM-dd)',
  `expire_date`       VARCHAR(20)  DEFAULT NULL COMMENT '过期日期',
  `next_vaccine_date` VARCHAR(20)  DEFAULT NULL COMMENT '下次接种日期',
  `location`          VARCHAR(200) DEFAULT NULL COMMENT '接种地点',
  `remarks`           TEXT         DEFAULT NULL COMMENT '备注',
  `created_by`        VARCHAR(100) DEFAULT NULL COMMENT '创建者 openid',
  `created_at`        DATETIME(3)  DEFAULT NULL COMMENT '创建时间',
  `updated_at`        DATETIME(3)  DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_cloud_id` (`cloud_id`),
  INDEX `idx_cat_id` (`cat_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='疫苗记录表';


-- ============================================================
-- 17. setting - 全局设置表 (KV 结构)
-- ============================================================
CREATE TABLE IF NOT EXISTS `setting` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT COMMENT '自增主键',
  `setting_key`   VARCHAR(100) NOT NULL COMMENT '设置项 key',
  `setting_value` JSON         DEFAULT NULL COMMENT '设置项值 (完整 JSON)',
  `mdate`         DATETIME(3)  DEFAULT NULL COMMENT '修改时间',
  PRIMARY KEY (`id`),
  UNIQUE INDEX `uk_setting_key` (`setting_key`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='全局设置表';


-- ============================================================
-- 完成后输出
-- ============================================================
SELECT 'All tables created successfully!' AS result;
