CREATE TABLE IF NOT EXISTS `per_user`
(
    `id`          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `account`     varchar(128)    NOT NULL COMMENT '账号',
    `name`        varchar(128)    NOT NULL COMMENT '名称',
    `email`       varchar(255)             DEFAULT NULL COMMENT '邮箱',
    `phone_prefix` varchar(32)             DEFAULT NULL COMMENT '电话前缀',
    `phone`       varchar(64)              DEFAULT NULL COMMENT '电话',
    `enable`      tinyint(1)      NOT NULL DEFAULT 1 COMMENT '状态',
    `mfa_enable`  tinyint(1)      NOT NULL DEFAULT 0 COMMENT 'MFA状态',
    `pwd`         varchar(64)             DEFAULT NULL COMMENT '密码',
    `origin`      int            NOT NULL DEFAULT 0 COMMENT '用户来源',
    `create_time` bigint                  DEFAULT NULL COMMENT '创建时间',
    `update_time` bigint                  DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_per_user_account` (`account`)
);

INSERT INTO `per_user` (`id`, `account`, `name`, `email`, `enable`, `mfa_enable`, `pwd`, `origin`, `create_time`, `update_time`)
SELECT 1, 'admin', '管理员', 'admin@dataease.local', 1, 0, MD5('DataEase@123456'), 0, UNIX_TIMESTAMP() * 1000, UNIX_TIMESTAMP() * 1000
WHERE NOT EXISTS (SELECT 1 FROM `per_user` WHERE `id` = 1);

INSERT INTO `core_menu` (`id`, `pid`, `type`, `name`, `component`, `menu_sort`, `icon`, `path`, `hidden`, `in_layout`, `auth`)
SELECT 121, 15, 2, 'user', 'system/user', 1, NULL, '/user', 0, 1, 1
WHERE NOT EXISTS (
    SELECT 1 FROM `core_menu` WHERE `id` = 121 OR (`pid` = 15 AND `name` = 'user')
);

INSERT INTO `per_role_menu` (`rid`, `menu_id`)
SELECT 1, 121
WHERE NOT EXISTS (
    SELECT 1 FROM `per_role_menu` WHERE `rid` = 1 AND `menu_id` = 121
);
