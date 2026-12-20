<template>
  <el-alert :type="result.type" :title="result.title" show-icon class="sql-result" @close="$emit('close')">
    <p v-for="(error, i) in result.errors" :key="'e' + i">{{ error }}</p>
    <p v-for="(warning, i) in result.warnings" :key="'w' + i">{{ warning }}</p>
    <p v-if="result.types.length">{{ sysText('共 {0} 条 SQL（{1}）', result.types.length, result.types.join(' → ')) }}</p>
    <p v-if="result.params.length">{{ sysText('识别到 {0} 个参数：{1}', result.params.length, result.params.join(', ')) }}</p>
    <p>{{ sysText('仅检查配置，未连接数据库或执行 SQL。') }}</p>
  </el-alert>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { sysText } from '@/locales/systemText'
import { checkButtonSql, type SqlContext } from './buttonSqlCheck'

const props = defineProps<SqlContext & { sql: string }>()
defineEmits<{ close: [] }>()
const result = computed(() => checkButtonSql(props.sql, props, sysText))
</script>

<style scoped>
.sql-result { margin-top: 10px; overflow-wrap: anywhere; }
p { margin: 3px 0; }
</style>
