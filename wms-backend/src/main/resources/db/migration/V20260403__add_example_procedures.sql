-- ====================================
-- 存储过程示例 - 用于测试存储过程调用功能
-- ====================================

-- 示例1: 简单增删改存储过程
-- 用途: 更新用户状态
-- 参数: p_user_id (用户ID), p_status (状态值), p_updated_by (操作人)
-- 简单模式配置: #{userId},#{status},#{updatedBy}
DELIMITER //
DROP PROCEDURE IF EXISTS sp_update_user_status //
CREATE PROCEDURE sp_update_user_status(
    IN p_user_id BIGINT,
    IN p_status INT,
    IN p_updated_by VARCHAR(50)
)
BEGIN
    UPDATE sys_user
    SET status = p_status,
        updated_by = p_updated_by,
        update_time = NOW()
    WHERE id = p_user_id;

    -- 返回影响的行数
    SELECT ROW_COUNT() as affected_rows;
END //
DELIMITER ;

-- 示例2: 带OUT参数的存储过程
-- 用途: 检查用户是否存在，并返回用户信息
-- 高级模式配置需要:
--   IN参数: p_username (VARCHAR)
--   OUT参数: p_exists (INT), p_user_id (BIGINT), p_status (INT)
DELIMITER //
DROP PROCEDURE IF EXISTS sp_check_user_exists //
CREATE PROCEDURE sp_check_user_exists(
    IN p_username VARCHAR(50),
    OUT p_exists INT,
    OUT p_user_id BIGINT,
    OUT p_status INT
)
BEGIN
    SELECT COUNT(*), id, status
    INTO p_exists, p_user_id, p_status
    FROM sys_user
    WHERE username = p_username AND deleted = 0
    LIMIT 1;
END //
DELIMITER ;

-- 示例3: 返回结果集的存储过程
-- 用途: 获取用户权限列表
-- 参数: p_user_id (用户ID)
-- 返回类型: resultSet
DELIMITER //
DROP PROCEDURE IF EXISTS sp_get_user_permissions //
CREATE PROCEDURE sp_get_user_permissions(
    IN p_user_id BIGINT
)
BEGIN
    SELECT
        p.id,
        p.permission_code,
        p.permission_name,
        p.permission_type
    FROM sys_user_role ur
    JOIN sys_role_permission rp ON ur.role_id = rp.role_id
    JOIN sys_permission p ON rp.permission_id = p.id
    WHERE ur.user_id = p_user_id
      AND ur.deleted = 0
      AND p.deleted = 0
    ORDER BY p.permission_code;
END //
DELIMITER ;

-- 示例4: 带INOUT参数的存储过程
-- 用途: 计数器，每次调用增加指定数值
-- 参数: p_counter (INOUT INT) - 输入增量，输出新的计数值
-- p_increment (INT) - 增量值
DELIMITER //
DROP PROCEDURE IF EXISTS sp_increment_counter //
CREATE PROCEDURE sp_increment_counter(
    INOUT p_counter INT,
    IN p_increment INT
)
BEGIN
    SET p_counter = p_counter + p_increment;
END //
DELIMITER ;

-- 示例5: 同时返回结果集和OUT参数
-- 用途: 获取用户统计信息
-- 返回类型: both
DELIMITER //
DROP PROCEDURE IF EXISTS sp_get_user_statistics //
CREATE PROCEDURE sp_get_user_statistics(
    IN p_role_id BIGINT,
    OUT p_total_count INT,
    OUT p_active_count INT
)
BEGIN
    -- 统计总数
    SELECT COUNT(*)
    INTO p_total_count
    FROM sys_user_role ur
    JOIN sys_user u ON ur.user_id = u.id
    WHERE ur.role_id = p_role_id
      AND u.deleted = 0;

    -- 统计激活用户数
    SELECT COUNT(*)
    INTO p_active_count
    FROM sys_user_role ur
    JOIN sys_user u ON ur.user_id = u.id
    WHERE ur.role_id = p_role_id
      AND u.deleted = 0
      AND u.status = 1;

    -- 返回用户列表结果集
    SELECT
        u.id,
        u.username,
        u.real_name,
        u.status,
        u.create_time
    FROM sys_user_role ur
    JOIN sys_user u ON ur.user_id = u.id
    WHERE ur.role_id = p_role_id
      AND u.deleted = 0
    ORDER BY u.create_time DESC;
END //
DELIMITER ;

-- 示例6: 批量操作的存储过程
-- 用途: 批量更新用户状态
-- 参数: p_user_ids (JSON字符串), p_status (状态值)
DELIMITER //
DROP PROCEDURE IF EXISTS sp_batch_update_user_status //
CREATE PROCEDURE sp_batch_update_user_status(
    IN p_user_ids TEXT,
    IN p_status INT,
    IN p_updated_by VARCHAR(50)
)
BEGIN
    DECLARE v_finished INTEGER DEFAULT 0;
    DECLARE v_user_id BIGINT;
    DECLARE v_index INTEGER DEFAULT 1;
    DECLARE v_id_value TEXT;

    -- 简单的逗号分隔ID解析
    -- 注意: 这是一个简化的实现，生产环境建议使用JSON函数
    WHILE v_index <= LENGTH(p_user_ids) - LENGTH(REPLACE(p_user_ids, ',', '')) + 1 DO
        SET v_id_value = SUBSTRING_INDEX(SUBSTRING_INDEX(p_user_ids, ',', v_index), ',', -1);

        IF v_id_value REGEXP '^[0-9]+$' THEN
            SET v_user_id = CAST(v_id_value AS UNSIGNED);
            UPDATE sys_user
            SET status = p_status,
                updated_by = p_updated_by,
                update_time = NOW()
            WHERE id = v_user_id;
        END IF;

        SET v_index = v_index + 1;
    END WHILE;

    SELECT ROW_COUNT() as affected_rows;
END //
DELIMITER ;

-- ====================================
-- 测试用例
-- ====================================

-- 测试1: 简单存储过程调用
-- CALL sp_update_user_status(1, 1, 'admin');

-- 测试2: 带OUT参数的存储过程
-- SET @v_exists = 0;
-- SET @v_user_id = 0;
-- SET @v_status = 0;
-- CALL sp_check_user_exists('admin', @v_exists, @v_user_id, @v_status);
-- SELECT @v_exists, @v_user_id, @v_status;

-- 测试3: 返回结果集
-- CALL sp_get_user_permissions(1);

-- 测试4: INOUT参数
-- SET @v_counter = 100;
-- CALL sp_increment_counter(@v_counter, 50);
-- SELECT @v_counter;

-- 测试5: 同时返回结果集和OUT参数
-- SET @v_total = 0;
-- SET @v_active = 0;
-- CALL sp_get_user_statistics(1, @v_total, @v_active);
-- SELECT @v_total, @v_active;
