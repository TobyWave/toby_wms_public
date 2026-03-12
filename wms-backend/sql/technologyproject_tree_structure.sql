-- =====================================================
-- 工艺流程树表结构改造脚本
-- 目的：将基于 status 字段的平铺数据改造为真正的树形结构
-- =====================================================

-- 1. 添加 parent_id 字段
ALTER TABLE technologyproject ADD COLUMN parent_id VARCHAR(50) COMMENT '父级ID，用于构建树形结构';

-- 2. 为现有数据添加索引（加快查询）
ALTER TABLE technologyproject ADD INDEX idx_parent_id (parent_id);

-- 3. 创建两个父节点记录（启用和禁用）
-- 注意：这里使用特殊的ID格式，确保不会与现有数据冲突
INSERT INTO technologyproject (technologyprojectid, projectname, status, parent_id, createtime, updatetime)
VALUES
  ('ROOT_ENABLED', '启用工艺', '1', NULL, NOW(), NOW()),
  ('ROOT_DISABLED', '禁用工艺', '0', NULL, NOW(), NOW());

-- 4. 更新现有数据，将 status=1 的数据关联到"启用"节点，status=0 的关联到"禁用"节点
-- 注意：如果 parent_id 已经有值则不更新
UPDATE technologyproject
SET parent_id = CASE
  WHEN status = 1 AND (parent_id IS NULL OR parent_id = '') THEN 'ROOT_ENABLED'
  WHEN status = 0 AND (parent_id IS NULL OR parent_id = '') THEN 'ROOT_DISABLED'
  ELSE parent_id
END
WHERE technologyprojectid NOT IN ('ROOT_ENABLED', 'ROOT_DISABLED');

-- 5. 验证数据
SELECT
  parent_id,
  COUNT(*) as count,
  GROUP_CONCAT(technologyprojectid SEPARATOR ', ') as sample_ids
FROM technologyproject
GROUP BY parent_id
ORDER BY parent_id;
