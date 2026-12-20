<template>
  <details :key="pageType" class="page-guide">
    <summary>{{ sysText('{0}配置说明', sysText(guides[pageType].title)) }}</summary>
    <ul>
      <li v-for="step in guides[pageType].steps" :key="step">{{ sysText(step) }}</li>
    </ul>
  </details>
</template>

<script setup lang="ts">
import { sysText } from '@/locales/systemText'
import type { MenuPageType } from '@/modules/system/types/menuConfig'

defineProps<{ pageType: MenuPageType }>()

const treeSetup = '在「树配置」中选择父子关系或分组模式，设置左树的层级和显示字段。'
const formSetup = '设置每行显示的表单列数，在「列配置」中指定只读字段。'
const guides: Record<MenuPageType, { title: string; steps: string[] }> = {
  directory: {
    title: '菜单目录',
    steps: ['菜单目录仅用于组织菜单结构，不需要配置数据库、列、按钮等信息。']
  },
  simple: {
    title: '简单页面',
    steps: [
      '在「数据源配置」中填写表名和查询 SQL，根据 SQL 生成列配置。',
      '在「列配置」中调整显示列和数据类型，在「按钮配置」中添加操作。'
    ]
  },
  master_detail: {
    title: '主从表页面',
    steps: [
      '先配置主表查询和列，再添加从表，在「从表信息」中设置字段映射。',
      '选中主表一行数据时，从表会根据 dataMapping 配置自动加载对应的关联数据',
      '支持多字段关联，可配置多个字段映射关系',
      '每个从表可以独立配置列、按钮和SQL查询'
    ]
  },
  tree_table: {
    title: '树表关联页面',
    steps: [
      treeSetup,
      '在「从表信息」中设置字段映射，选中树节点后自动筛选右侧列表。',
      '第一个从表关联左树，后续从表的父字段取自第一个从表的选中行。'
    ]
  },
  tree_grid: {
    title: '树形表格',
    steps: [
      '查询需返回唯一的节点字段和父节点字段，例如 id 和 parent_id。在「树形层级」中填写对应列名。',
      '按完整结果构建层级，最多 2000 条，超限请缩小查询范围'
    ]
  },
  tabs: {
    title: '多标签组合页面',
    steps: [
      '在「组合菜单」中按展示顺序选择动态菜单，每个菜单对应一个标签页。',
      '用户只能查看已授权的菜单，组合页面不能嵌套。'
    ]
  },
  form: {
    title: '独立表单',
    steps: [
      formSetup,
      '在「按钮配置」中配置新增和修改 SQL。保存时每类取首个 SQL 按钮，每个按钮限一条语句。'
    ]
  },
  document: {
    title: '单据编辑',
    steps: [
      formSetup,
      '将单头主键映射到明细表的关联字段，保存时单头和明细在同一事务中提交。',
      '单头使用新增、修改 SQL 按钮，明细另支持删除。每类取首个 SQL 按钮，每个按钮限单条语句，编辑建议带版本条件。'
    ]
  },
  tree_flow: {
    title: '树表流程图页面',
    steps: [
      treeSetup,
      '将首个从表关联到左树，在「流程图配置」中选用该表的节点唯一标识和节点名称。',
      '要保存拖动后的位置，请绑定横坐标、纵坐标和保存位置按钮。'
    ]
  }
}
</script>

<style scoped>
.page-guide {
  margin-bottom: 12px;
  border-radius: var(--el-border-radius-base);
  background: var(--el-fill-color-light);
  color: var(--el-text-color-regular);
  font-size: 13px;
  line-height: 1.7;
}

summary {
  padding: 6px 12px;
  cursor: pointer;
  font-weight: 500;
}

summary:hover {
  color: var(--el-color-primary);
}

ul {
  margin: 0;
  padding: 0 16px 10px 32px;
}
</style>
