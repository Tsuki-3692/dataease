CREATE TABLE IF NOT EXISTS `per_role`
(
    `id`          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `name`        varchar(255)    NOT NULL COMMENT '角色名称',
    `type_code`   int             NOT NULL DEFAULT 0 COMMENT '类型',
    `description` varchar(1024)            DEFAULT NULL COMMENT '描述',
    `readonly`    tinyint(1)      NOT NULL DEFAULT 0 COMMENT '只读',
    `root`        tinyint(1)      NOT NULL DEFAULT 0 COMMENT '根结点',
    `create_time` bigint                   DEFAULT NULL COMMENT '创建时间',
    `update_time` bigint                   DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`)
);

CREATE TABLE IF NOT EXISTS `per_user_role`
(
    `id`          bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `uid`         bigint          NOT NULL COMMENT '用户ID',
    `rid`         bigint          NOT NULL COMMENT '角色ID',
    `oid`         bigint                   DEFAULT NULL COMMENT '组织ID',
    `create_time` bigint                   DEFAULT NULL COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_per_user_role_uid` (`uid`),
    KEY `idx_per_user_role_rid` (`rid`)
);

CREATE TABLE IF NOT EXISTS `per_role_menu`
(
    `id`      bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `rid`     bigint          NOT NULL COMMENT '角色ID',
    `menu_id` bigint          NOT NULL COMMENT '菜单ID',
    PRIMARY KEY (`id`),
    KEY `idx_per_role_menu_rid` (`rid`)
);

CREATE TABLE IF NOT EXISTS `per_role_permission`
(
    `id`         bigint unsigned NOT NULL AUTO_INCREMENT COMMENT '主键',
    `rid`        bigint          NOT NULL COMMENT '角色ID',
    `permission` varchar(255)    NOT NULL COMMENT '权限表达式',
    `busi_flag`  varchar(64)              DEFAULT NULL COMMENT '业务标识',
    PRIMARY KEY (`id`),
    KEY `idx_per_role_permission_rid` (`rid`)
);

INSERT INTO `per_role` (`id`, `name`, `type_code`, `description`, `readonly`, `root`, `create_time`, `update_time`)
SELECT 1, '系统管理员', 0, '系统内置角色', 1, 1, UNIX_TIMESTAMP() * 1000, UNIX_TIMESTAMP() * 1000
WHERE NOT EXISTS (SELECT 1 FROM `per_role` WHERE `id` = 1);

INSERT INTO `per_user_role` (`uid`, `rid`, `oid`, `create_time`)
SELECT 1, 1, 1, UNIX_TIMESTAMP() * 1000
WHERE NOT EXISTS (SELECT 1 FROM `per_user_role` WHERE `uid` = 1 AND `rid` = 1);

INSERT INTO `per_role_menu` (`rid`, `menu_id`)
SELECT 1, `id`
FROM `core_menu`
WHERE `auth` = 1
  AND NOT EXISTS (
    SELECT 1 FROM `per_role_menu` WHERE `rid` = 1 AND `menu_id` = `core_menu`.`id`
);

INSERT INTO `per_role_permission` (`rid`, `permission`, `busi_flag`)
SELECT 1, '*', NULL
WHERE NOT EXISTS (SELECT 1 FROM `per_role_permission` WHERE `rid` = 1 AND `permission` = '*');

INSERT INTO `core_menu` (`id`, `pid`, `type`, `name`, `component`, `menu_sort`, `icon`, `path`, `hidden`, `in_layout`, `auth`)
SELECT 120, 15, 2, 'role', 'system/role', 2, NULL, '/role', 0, 1, 1
WHERE NOT EXISTS (
    SELECT 1 FROM `core_menu` WHERE `id` = 120 OR (`pid` = 15 AND `name` = 'role')
);
