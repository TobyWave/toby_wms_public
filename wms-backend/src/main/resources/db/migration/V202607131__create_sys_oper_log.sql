-- ====================================
-- sys_oper_log 操作日志表
-- 对齐实体 com.example.wms.entity.SysOperLog
-- ====================================

CREATE TABLE IF NOT EXISTS `sys_oper_log` (
  `id`             BIGINT       NOT NULL                COMMENT '日志ID（雪花算法）',
  `module`         VARCHAR(50)  DEFAULT NULL             COMMENT '模块名称',
  `business_type`  VARCHAR(20)  DEFAULT NULL             COMMENT '业务类型 INSERT/UPDATE/DELETE/QUERY/EXPORT',
  `method`         VARCHAR(200) DEFAULT NULL             COMMENT '方法名称',
  `request_method` VARCHAR(10)  DEFAULT NULL             COMMENT '请求方式 GET/POST/PUT/DELETE',
  `oper_url`       VARCHAR(500) DEFAULT NULL             COMMENT '请求URL',
  `oper_ip`        VARCHAR(50)  DEFAULT NULL             COMMENT '主机地址',
  `oper_location`  VARCHAR(200) DEFAULT NULL             COMMENT '操作地点',
  `oper_param`     LONGTEXT     DEFAULT NULL             COMMENT '请求参数(JSON)',
  `json_result`    LONGTEXT     DEFAULT NULL             COMMENT '返回参数(JSON)',
  `status`         TINYINT(1)   DEFAULT NULL             COMMENT '操作状态 0=失败 1=成功',
  `error_msg`      TEXT         DEFAULT NULL             COMMENT '错误消息',
  `cost_time`      BIGINT       DEFAULT NULL             COMMENT '消耗时间(毫秒)',
  `oper_time`      DATETIME     NOT NULL                 COMMENT '操作时间',
  `oper_user_id`   BIGINT       DEFAULT NULL             COMMENT '操作用户ID',
  `oper_username`  VARCHAR(50)  DEFAULT NULL             COMMENT '操作用户名',
  `create_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `create_by`      VARCHAR(50)  DEFAULT NULL             COMMENT '创建人',
  `update_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `update_by`      VARCHAR(50)  DEFAULT NULL             COMMENT '更新人',
  `deleted`        TINYINT(1)   DEFAULT 0                COMMENT '删除标识 0=未删 1=已删',
  PRIMARY KEY (`id`),
  KEY `idx_oper_time`          (`oper_time`),
  KEY `idx_business_type_time` (`business_type`, `oper_time`),
  KEY `idx_user_time`          (`oper_user_id`, `oper_time`),
  KEY `idx_username`           (`oper_username`),
  KEY `idx_module`             (`module`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志表';
