SET @column_exists := (
    SELECT COUNT(*)
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'per_user'
      AND COLUMN_NAME = 'pwd'
);

SET @alter_sql := IF(
    @column_exists = 0,
    'ALTER TABLE `per_user` ADD COLUMN `pwd` varchar(64) DEFAULT NULL COMMENT ''密码'' AFTER `mfa_enable`;',
    'SELECT 1;'
);

PREPARE stmt FROM @alter_sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
