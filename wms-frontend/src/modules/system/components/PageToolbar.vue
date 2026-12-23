<template>
  <div class="page-toolbar" :class="barClass" role="toolbar">
    <div class="page-toolbar__main">
      <slot name="prefix" />
      <el-button
        v-for="btn in groups.add"
        :key="btn.id || btn.buttonCode"
        v-bind="menuToolbarButtonProps(btn)"
        :icon="menuButtonIcon(btn)"
        :disabled="isDisabled(btn)"
        @click="emit('action', btn)"
      >
        {{ label(btn) }}
      </el-button>
      <el-button
        v-for="btn in groups.edit"
        :key="btn.id || btn.buttonCode"
        v-bind="menuToolbarButtonProps(btn)"
        :icon="menuButtonIcon(btn)"
        :disabled="isDisabled(btn)"
        @click="emit('action', btn)"
      >
        {{ label(btn) }}
      </el-button>
      <span v-if="showSplit" class="page-toolbar__split" aria-hidden="true" />
      <el-button
        v-for="btn in groups.business"
        :key="btn.id || btn.buttonCode"
        v-bind="menuToolbarButtonProps(btn)"
        :icon="menuButtonIcon(btn)"
        :disabled="isDisabled(btn)"
        @click="emit('action', btn)"
      >
        {{ label(btn) }}
      </el-button>
    </div>
    <div v-if="groups.danger.length" class="page-toolbar__danger">
      <el-button
        v-for="btn in groups.danger"
        :key="btn.id || btn.buttonCode"
        v-bind="menuToolbarButtonProps(btn)"
        :icon="menuButtonIcon(btn)"
        :disabled="isDisabled(btn)"
        @click="emit('action', btn)"
      >
        {{ label(btn) }}
      </el-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { ButtonConfig } from '../types/menuConfig'
import { groupToolbarButtons, menuButtonIcon, menuToolbarButtonProps } from '../menuButtonStyle'

const props = defineProps<{
  buttons: ButtonConfig[]
  label: (button: ButtonConfig) => string
  disabled?: boolean
  buttonDisabled?: (button: ButtonConfig) => boolean
  barClass?: string
}>()
const emit = defineEmits<{ action: [button: ButtonConfig] }>()
const groups = computed(() => groupToolbarButtons(props.buttons))
const showSplit = computed(() =>
  (groups.value.add.length + groups.value.edit.length) > 0 && groups.value.business.length > 0
)
const isDisabled = (btn: ButtonConfig) => props.buttonDisabled ? props.buttonDisabled(btn) : !!props.disabled
</script>
