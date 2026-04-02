-- 为通知表添加目标类型和批量追踪字段
ALTER TABLE sys_notification
ADD COLUMN target_type VARCHAR(10) DEFAULT 'USER'
    COMMENT '目标类型: USER-单个用户, ROLE-按角色, ALL-全员广播',
ADD COLUMN target_id BIGINT DEFAULT NULL
    COMMENT '目标ID: 当target_type=ROLE时存储角色ID',
ADD COLUMN batch_id BIGINT DEFAULT NULL
    COMMENT '批量ID: 用于追踪同一次群发操作的通知记录',
ADD INDEX idx_batch_target (batch_id, user_id),
ADD INDEX idx_target (target_type, target_id);
