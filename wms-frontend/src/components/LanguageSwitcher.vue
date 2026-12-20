<template>
  <el-dropdown trigger="click" @command="handleLanguageChange">
    <span class="language-switcher" :class="{ compact }" :title="currentLanguage?.nativeName">
      <el-icon><Switch /></el-icon>
      <span v-if="!compact" class="language-text">{{ currentLanguage?.nativeName }}</span>
      <span v-if="!compact" class="language-icon">{{ currentLanguage?.icon }}</span>
    </span>
    <template #dropdown>
      <el-dropdown-menu>
        <el-dropdown-item
          v-for="lang in availableLanguages"
          :key="lang.code"
          :command="lang.code"
          :class="{ 'is-active': lang.code === locale }"
        >
          <span class="lang-icon">{{ lang.icon }}</span>
          <span class="lang-name">{{ lang.nativeName }}</span>
          <el-icon v-if="lang.isDefault" class="is-default-icon"><StarFilled /></el-icon>
        </el-dropdown-item>
      </el-dropdown-menu>
    </template>
  </el-dropdown>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useLocaleStore } from '@/store/modules/locale'
import { ElMessage } from 'element-plus'
import { StarFilled, Switch } from '@element-plus/icons-vue'

defineProps<{ compact?: boolean }>()
const router = useRouter()
const localeStore = useLocaleStore()

const locale = computed(() => localeStore.locale)
const availableLanguages = computed(() => localeStore.availableLanguages)
const currentLanguage = computed(() => localeStore.currentLanguage)

const handleLanguageChange = (langCode: string) => {
  if (langCode === locale.value) return

  localeStore.setLocale(langCode)

  // 刷新当前页面以应用新语言
  router.go(0)

  ElMessage.success(`已切换到 ${currentLanguage.value?.nativeName}`)
}
</script>

<style scoped lang="scss">
.language-switcher {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 8px 12px;
  cursor: pointer;
  transition: all 0.3s;

  &:hover {
    background: rgba(64, 158, 255, 0.1);
    border-radius: 4px;
  }

  &.compact { padding: 6px; }
  .language-text {
    font-size: 14px;
    color: #606266;
  }

  .language-icon {
    font-size: 16px;
  }
}

.el-dropdown-menu {
  .el-dropdown-item {
    display: flex;
    align-items: center;
    gap: 8px;

    .lang-icon {
      font-size: 18px;
    }

    .lang-name {
      flex: 1;
    }

    .is-default-icon {
      color: #f5a623;
      font-size: 14px;
    }

    &.is-active {
      background: #ecf5ff;
      color: #409eff;
    }
  }
}
</style>
