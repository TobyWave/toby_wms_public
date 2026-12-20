<template>
  <el-dialog
    v-model="visible"
    :title="title"
    width="65%"
    :close-on-click-modal="false"
    @close="handleClose"
  >
    <div class="i18n-config-container" v-loading="loading">
      <GuideLink topic="publish" />
      <!-- 语言选择器 -->
      <div class="language-selector">
        <el-space>
          <span class="label-text">{{ sysText('选择语言:') }}</span>
          <el-radio-group v-model="currentLocale" size="large">
            <el-radio-button
              v-for="lang in availableLanguages"
              :key="lang.code"
              :label="lang.code"
            >
              {{ lang.icon }} {{ lang.nativeName }}
            </el-radio-button>
          </el-radio-group>
        </el-space>
      </div>

      <!-- 配置表格 -->
      <el-tabs v-model="activeTab" type="border-card" class="config-tabs">
        <!-- 菜单名称 -->
        <el-tab-pane :label="sysText('菜单名称')" name="menuName">
          <el-form label-width="120px">
            <el-form-item :label="sysText('菜单名称')">
              <el-input
                v-model="i18nConfig.menuName[currentLocale]"
                :placeholder="sysText('请输入菜单名称')"
              />
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- 列配置 -->
        <el-tab-pane :label="sysText('列配置')" name="columns">
          <el-table :data="columnsWithI18n" border max-height="500">
            <el-table-column :label="sysText('字段名')" prop="field" width="150" fixed />

            <el-table-column :label="sysText('列名')" width="200">
              <template #default="{ row }">
                <el-input
                  v-model="row.i18n.label[currentLocale]"
                  :placeholder="sysText('请输入列名')"
                  size="small"
                />
              </template>
            </el-table-column>

            <el-table-column :label="sysText('占位符')" width="200">
              <template #default="{ row }">
                <el-input
                  v-model="row.i18n.placeholder[currentLocale]"
                  :placeholder="sysText('请输入占位符')"
                  size="small"
                />
              </template>
            </el-table-column>

            <el-table-column :label="sysText('验证消息')" width="300">
              <template #default="{ row }">
                <div v-if="row.i18n.validationMessages && Object.keys(row.i18n.validationMessages).length > 0" class="validation-messages">
                  <div
                    v-for="(msg, ruleType) in row.i18n.validationMessages"
                    :key="ruleType"
                    class="validation-item"
                  >
                    <el-tag size="small">{{ ruleType }}</el-tag>
                    <el-input
                      v-model="msg[currentLocale]"
                      :placeholder="sysText('请输入验证消息')"
                      size="small"
                    />
                  </div>
                </div>
                <el-button icon="Plus" v-else type="primary" link size="small" @click="addValidationMessage(row)">
                  {{ sysText('添加验证消息') }}
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 按钮配置 -->
        <el-tab-pane :label="sysText('按钮配置')" name="buttons">
          <el-table :data="buttonsWithI18n" border max-height="500">
            <el-table-column :label="sysText('按钮编码')" prop="buttonCode" width="150" fixed />

            <el-table-column :label="sysText('按钮文本')" width="200">
              <template #default="{ row }">
                <el-input
                  v-model="row.i18n.label[currentLocale]"
                  :placeholder="sysText('请输入按钮文本')"
                  size="small"
                />
              </template>
            </el-table-column>

            <el-table-column :label="sysText('提示文本')" width="200">
              <template #default="{ row }">
                <el-input
                  v-model="row.i18n.tooltip[currentLocale]"
                  :placeholder="sysText('请输入提示文本')"
                  size="small"
                />
              </template>
            </el-table-column>
          </el-table>
        </el-tab-pane>

        <!-- 从表配置 -->
        <el-tab-pane :label="sysText('从表配置')" name="detailTables" v-if="detailTablesWithI18n.length > 0">
          <el-tabs v-model="activeDetailTabIndex" type="card">
            <el-tab-pane
              v-for="(detailTable, index) in detailTablesWithI18n"
              :key="index"
              :label="detailTable.tableLabel || `${sysText('从表')}${index + 1}`"
              :name="String(index)"
            >
              <div class="detail-table-config">
                <el-form label-width="120px">
                  <el-form-item :label="sysText('从表名称')">
                    <el-input
                      v-model="detailTable.i18n.tableLabel[currentLocale]"
                      :placeholder="sysText('请输入从表名称')"
                    />
                  </el-form-item>
                </el-form>

                <!-- 从表列配置 -->
                <div class="subsection-title">{{ sysText('列配置') }}</div>
                <el-table :data="detailTable.columnsWithI18n" border max-height="300">
                  <el-table-column :label="sysText('字段名')" prop="field" width="120" />
                  <el-table-column :label="sysText('列名')" width="180">
                    <template #default="{ row }">
                      <el-input
                        v-model="row.i18n.label[currentLocale]"
                        :placeholder="sysText('请输入列名')"
                        size="small"
                      />
                    </template>
                  </el-table-column>
                </el-table>

                <!-- 从表按钮配置 -->
                <div class="subsection-title">{{ sysText('按钮配置') }}</div>
                <el-table :data="detailTable.buttonsWithI18n" border max-height="300">
                  <el-table-column :label="sysText('按钮编码')" prop="buttonCode" width="150" />
                  <el-table-column :label="sysText('按钮文本')" width="180">
                    <template #default="{ row }">
                      <el-input
                        v-model="row.i18n.label[currentLocale]"
                        :placeholder="sysText('请输入按钮文本')"
                        size="small"
                      />
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </el-tab-pane>
          </el-tabs>
        </el-tab-pane>

        <!-- 弹窗按钮配置 -->
        <el-tab-pane :label="sysText('弹窗按钮')" name="dialogButtons">
          <el-form label-width="120px">
            <!-- 选择弹窗按钮 -->
            <el-form-item :label="sysText('选择弹窗按钮')">
              <el-select
                v-model="selectedDialogButton"
                :placeholder="sysText('请选择要配置翻译的弹窗按钮')"
                style="width: 100%"
              >
                <el-option
                  v-for="option in dialogButtonOptions"
                  :key="option.value"
                  :label="option.label"
                  :value="option.value"
                />
              </el-select>
            </el-form-item>

            <!-- 配置区域（选中按钮后显示） -->
            <div v-if="selectedDialogButton" class="dialog-button-config">
              <!-- 页面标题 -->
              <div class="config-section">
                <h4>{{ sysText('页面标题') }}</h4>
                <!-- @ts-expect-error -->
                <el-input
                  :model-value="currentDialogConfig.pageTitle?.[currentLocale] || ''"
                  @input="(val: any) => updateDialogTitle(val)"
                  :placeholder="sysText('请输入页面标题')"
                />
              </div>

              <!-- 列字段翻译 -->
              <div v-if="availableColumns.length > 0" class="config-section">
                <h4>{{ sysText('列字段翻译') }}</h4>
                <el-table :data="availableColumns" border max-height="300">
                  <el-table-column :label="sysText('字段名')" prop="field" width="150" />
                  <el-table-column :label="sysText('列名')" width="200">
                    <template #default="{ row }">
                      <!-- @ts-expect-error -->
                      <el-input
                        :model-value="currentDialogConfig.columns?.[row.field]?.label?.[currentLocale] || ''"
                        @input="(val: any) => updateColumnLabel(row.field, val)"
                        :placeholder="sysText('请输入列名')"
                        size="small"
                      />
                    </template>
                  </el-table-column>
                </el-table>
              </div>

              <!-- 按钮翻译 -->
              <div v-if="availableButtons.length > 0" class="config-section">
                <h4>{{ sysText('按钮翻译') }}</h4>
                <el-table :data="availableButtons" border max-height="300">
                  <el-table-column :label="sysText('按钮编码')" prop="buttonCode" width="150" />
                  <el-table-column :label="sysText('按钮文本')" width="200">
                    <template #default="{ row }">
                      <!-- @ts-expect-error -->
                      <el-input
                        :model-value="currentDialogConfig.buttons?.[row.buttonCode]?.label?.[currentLocale] || ''"
                        @input="(val: any) => updateButtonLabel(row.buttonCode, val)"
                        :placeholder="sysText('请输入按钮文本')"
                        size="small"
                      />
                    </template>
                  </el-table-column>
                </el-table>
              </div>

              <!-- 从表翻译 (仅主从表和树表关联页面显示) -->
              <div v-if="dialogDetailTablesWithI18n.length > 0" class="config-section">
                <h4>{{ sysText('从表翻译') }}</h4>
                <el-tabs v-model="activeDialogDetailTabIndex" type="card">
                  <el-tab-pane
                    v-for="(detailTable, index) in dialogDetailTablesWithI18n"
                    :key="index"
                    :label="detailTable.tableLabel"
                    :name="String(index)"
                  >
                    <div class="detail-table-config">
                      <el-form label-width="120px">
                        <el-form-item :label="sysText('从表名称')">
                          <!-- @ts-expect-error -->
                          <el-input
                            :model-value="detailTable.i18n.tableLabel[currentLocale] || ''"
                            @input="(val: any) => updateDetailTableLabel(detailTable.tableKey, val)"
                            :placeholder="sysText('请输入从表名称')"
                          />
                        </el-form-item>
                      </el-form>

                      <!-- 从表列配置 -->
                      <div class="subsection-title">{{ sysText('列配置') }}</div>
                      <el-table :data="detailTable.columnsWithI18n" border max-height="300">
                        <el-table-column :label="sysText('字段名')" prop="field" width="150" />
                        <el-table-column :label="sysText('列名')" width="200">
                          <template #default="{ row }">
                            <!-- @ts-expect-error -->
                            <el-input
                              :model-value="row.i18n.label[currentLocale] || ''"
                              @input="(val: any) => updateDetailTableColumnLabel(detailTable.tableKey, row.field, val)"
                              :placeholder="sysText('请输入列名')"
                              size="small"
                            />
                          </template>
                        </el-table-column>
                      </el-table>

                      <!-- 从表按钮配置 -->
                      <div class="subsection-title">{{ sysText('按钮配置') }}</div>
                      <el-table :data="detailTable.buttonsWithI18n" border max-height="300">
                        <el-table-column :label="sysText('按钮编码')" prop="buttonCode" width="150" />
                        <el-table-column :label="sysText('按钮文本')" width="200">
                          <template #default="{ row }">
                            <!-- @ts-expect-error -->
                            <el-input
                              :model-value="row.i18n.label[currentLocale] || ''"
                              @input="(val: any) => updateDetailTableButtonLabel(detailTable.tableKey, row.buttonCode, val)"
                              :placeholder="sysText('请输入按钮文本')"
                              size="small"
                            />
                          </template>
                        </el-table-column>
                      </el-table>
                    </div>
                  </el-tab-pane>
                </el-tabs>
              </div>
            </div>

            <!-- 未选中按钮时的提示 -->
            <el-empty
              v-else
              :description="sysText('请先选择一个弹窗按钮进行配置')"
              :image-size="100"
            />
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </div>

    <template #footer>
      <el-space>
        <el-button icon="Close" @click="handleClose">{{ sysText('取消') }}</el-button>
        <el-button icon="Check" type="primary" @click="handleSave">{{ sysText('保存') }}</el-button>
      </el-space>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import GuideLink from '@/modules/system/views/menu/editor/GuideLink.vue'
import { sysText } from '@/locales/systemText'
import { showFailure } from '@/utils/requestError'
import { ref, computed, watch, onMounted } from 'vue'
import { useLocaleStore, type Language } from '@/store/modules/locale'

interface Props {
  modelValue: boolean
  menuId?: number | string
  pageName?: string
  i18nJson?: string
  columnList?: any[]
  buttonList?: any[]
  detailTableList?: any[]
}

interface Emits {
  (e: 'update:modelValue', value: boolean): void
  (e: 'save', i18nJson: string): void
}

const props = defineProps<Props>()
const emit = defineEmits<Emits>()

const localeStore = useLocaleStore()

const visible = computed({
  get: () => {
    return props.modelValue
  },
  set: (val) => {
    emit('update:modelValue', val)
  }
})

const title = computed(() => sysText('多语言配置'))
const loading = ref(false)

// 当前选择的语言
const currentLocale = ref(localeStore.locale)

// 可用语言列表
const availableLanguages = computed(() => {
  return localeStore.availableLanguages
})

// 激活的标签页
const activeTab = ref('menuName')
const activeDetailTabIndex = ref('0')

// ========== 弹窗按钮配置相关 ==========
// 选中的弹窗按钮
const selectedDialogButton = ref<any>(null)
// 当前弹窗的翻译配置
const currentDialogConfig = ref<any>({
  pageTitle: {},
  columns: {},
  buttons: {},
  filters: {},
  detailTables: {}
})
// 可用的列列表（从 pageConfig 获取）
const availableColumns = ref<any[]>([])
// 可用的按钮列表（从 pageConfig 获取）
const availableButtons = ref<any[]>([])
// 可用的从表列表（从 pageConfig 获取）
const availableDetailTables = ref<any[]>([])
// 弹窗从表激活的标签页
const activeDialogDetailTabIndex = ref('0')

// i18n 配置
const i18nConfig = ref<any>({
  menuName: {},
  columns: {},
  buttons: {},
  detailTables: {}
})

// 处理后的列配置（带 i18n）
const columnsWithI18n = computed(() => {
  if (!props.columnList) return []

  return props.columnList.map(col => {
    const field = col.field
    if (!i18nConfig.value.columns[field]) {
      i18nConfig.value.columns[field] = {
        label: {},
        placeholder: {},
        validationMessages: {}
      }
    }

    // 初始化 i18n 配置，从 columnName 获取默认值
    if (!i18nConfig.value.columns[field].label['zh-CN']) {
      i18nConfig.value.columns[field].label['zh-CN'] = col.columnName || ''
    }
    if (!i18nConfig.value.columns[field].label['en-US']) {
      i18nConfig.value.columns[field].label['en-US'] = ''
    }

    return {
      field: field,
      i18n: i18nConfig.value.columns[field]
    }
  })
})

// 处理后的按钮配置（带 i18n）
const buttonsWithI18n = computed(() => {
  if (!props.buttonList) return []

  return props.buttonList.map(btn => {
    const code = btn.buttonCode || btn.typeCode
    if (!i18nConfig.value.buttons[code]) {
      i18nConfig.value.buttons[code] = {
        label: {},
        tooltip: {}
      }
    }

    // 初始化 i18n 配置，从 buttonName 获取默认值
    if (!i18nConfig.value.buttons[code].label['zh-CN']) {
      i18nConfig.value.buttons[code].label['zh-CN'] = btn.buttonName || ''
    }
    if (!i18nConfig.value.buttons[code].label['en-US']) {
      i18nConfig.value.buttons[code].label['en-US'] = ''
    }

    return {
      buttonCode: code,
      i18n: i18nConfig.value.buttons[code]
    }
  })
})

// 处理后的从表配置（带 i18n）
const detailTablesWithI18n = computed(() => {
  if (!props.detailTableList) return []

  return props.detailTableList.map((dt, index) => {
    const tableIndex = String(index)
    if (!i18nConfig.value.detailTables[tableIndex]) {
      i18nConfig.value.detailTables[tableIndex] = {
        tableLabel: {},
        columns: {},
        buttons: {}
      }
    }

    const tableI18n = i18nConfig.value.detailTables[tableIndex]

    // 如果从表标签 zh-CN 没有值，从 tableLabel 迁移
    if (!tableI18n.tableLabel['zh-CN'] && dt.tableLabel) {
      tableI18n.tableLabel['zh-CN'] = dt.tableLabel
    }

    return {
      tableLabel: dt.tableLabel,
      i18n: tableI18n,
      columnsWithI18n: (dt.columnList || []).map((col: any) => {
        const field = col.field
        if (!tableI18n.columns[field]) {
          tableI18n.columns[field] = { label: {} }
        }
        // 如果 zh-CN 没有值，从 columnName 迁移
        if (!tableI18n.columns[field].label['zh-CN']) {
          tableI18n.columns[field].label['zh-CN'] = ''
        }
        if (!tableI18n.columns[field].label['en-US']) {
          tableI18n.columns[field].label['en-US'] = ''
        }
        return {
          field: field,
          i18n: tableI18n.columns[field]
        }
      }),
      buttonsWithI18n: (dt.buttonList || []).map((btn: any) => {
        const code = btn.buttonCode || btn.typeCode
        if (!tableI18n.buttons[code]) {
          tableI18n.buttons[code] = { label: {} }
        }
        // 初始化空的 i18n 配置（不再从旧字段迁移）
        if (!tableI18n.buttons[code].label['zh-CN']) {
          tableI18n.buttons[code].label['zh-CN'] = ''
        }
        if (!tableI18n.buttons[code].label['en-US']) {
          tableI18n.buttons[code].label['en-US'] = ''
        }
        return {
          buttonCode: code,
          i18n: tableI18n.buttons[code]
        }
      })
    }
  })
})

// 弹窗按钮从表配置（带 i18n）
const dialogDetailTablesWithI18n = computed(() => {
  if (!availableDetailTables.value || availableDetailTables.value.length === 0) {
    return []
  }

  return availableDetailTables.value.map((dt, index) => {
    const tableKey = `detail_${index}`

    if (!currentDialogConfig.value.detailTables) {
      currentDialogConfig.value.detailTables = {}
    }
    if (!currentDialogConfig.value.detailTables[tableKey]) {
      currentDialogConfig.value.detailTables[tableKey] = {
        tableLabel: {},
        columns: {},
        buttons: {}
      }
    }

    const tableI18n = currentDialogConfig.value.detailTables[tableKey]

    return {
      tableLabel: dt.tableLabel || `${sysText('从表')}${index + 1}`,
      tableKey: tableKey,
      i18n: tableI18n,
      columnsWithI18n: (dt.columnList || []).map((col: any) => {
        const field = col.field
        if (!tableI18n.columns[field]) {
          tableI18n.columns[field] = { label: {} }
        }
        if (!tableI18n.columns[field].label['zh-CN']) {
          tableI18n.columns[field].label['zh-CN'] = col.columnName || ''
        }
        if (!tableI18n.columns[field].label['en-US']) {
          tableI18n.columns[field].label['en-US'] = ''
        }
        return { field: field, i18n: tableI18n.columns[field] }
      }),
      buttonsWithI18n: (dt.buttonList || []).map((btn: any) => {
        const code = btn.buttonCode || btn.typeCode
        if (!tableI18n.buttons[code]) {
          tableI18n.buttons[code] = { label: {} }
        }
        if (!tableI18n.buttons[code].label['zh-CN']) {
          tableI18n.buttons[code].label['zh-CN'] = btn.buttonName || ''
        }
        if (!tableI18n.buttons[code].label['en-US']) {
          tableI18n.buttons[code].label['en-US'] = ''
        }
        return { buttonCode: code, i18n: tableI18n.buttons[code] }
      })
    }
  })
})

// 初始化数据
// 异步组件首次挂载时，对话框可能已打开。
onMounted(() => {
  if (props.modelValue) loadI18nConfig()
})

watch(() => props.modelValue, (newVal) => {
  if (newVal) {
    loadI18nConfig()
  }
})

// 加载 i18n 配置
const loadI18nConfig = () => {
  // 重置配置，避免保留上一个菜单的数据
  i18nConfig.value = {
    menuName: {},
    columns: {},
    buttons: {},
    detailTables: {}
  }

  if (props.i18nJson) {
    try {
      const parsed = JSON.parse(props.i18nJson)
      // 合并配置
      Object.assign(i18nConfig.value, parsed)
    } catch (e) {
      // Ignore JSON parse errors
    }
  }

  // 如果菜单名称的 zh-CN 没有值，从 pageName 迁移
  if (!i18nConfig.value.menuName) {
    i18nConfig.value.menuName = {}
  }
  if (!i18nConfig.value.menuName['zh-CN'] && props.pageName) {
    i18nConfig.value.menuName['zh-CN'] = props.pageName
  }

  // 确保当前语言的键存在
  ensureLocaleKeys(currentLocale.value)
}

// 确保语言键存在
const ensureLocaleKeys = (locale: string) => {
  // 菜单名称
  if (!i18nConfig.value.menuName) i18nConfig.value.menuName = {}
  if (!i18nConfig.value.menuName[locale]) i18nConfig.value.menuName[locale] = ''

  // 列配置
  Object.values(i18nConfig.value.columns).forEach((col: any) => {
    if (!col.label) col.label = {}
    if (!col.placeholder) col.placeholder = {}
    if (!col.validationMessages) col.validationMessages = {}
    if (!col.label[locale]) col.label[locale] = ''
    if (!col.placeholder[locale]) col.placeholder[locale] = ''
  })

  // 按钮配置
  Object.values(i18nConfig.value.buttons).forEach((btn: any) => {
    if (!btn.label) btn.label = {}
    if (!btn.tooltip) btn.tooltip = {}
    if (!btn.label[locale]) btn.label[locale] = ''
    if (!btn.tooltip[locale]) btn.tooltip[locale] = ''
  })

  // 从表配置
  Object.values(i18nConfig.value.detailTables).forEach((dt: any) => {
    if (!dt.tableLabel) dt.tableLabel = {}
    if (!dt.tableLabel[locale]) dt.tableLabel[locale] = ''
    if (!dt.columns) dt.columns = {}
    if (!dt.buttons) dt.buttons = {}
    Object.values(dt.columns).forEach((col: any) => {
      if (!col.label) col.label = {}
      if (!col.label[locale]) col.label[locale] = ''
    })
    Object.values(dt.buttons).forEach((btn: any) => {
      if (!btn.label) btn.label = {}
      if (!btn.label[locale]) btn.label[locale] = ''
    })
  })
}

// 添加验证消息
const addValidationMessage = (row: any) => {
  if (!row.i18n.validationMessages) {
    row.i18n.validationMessages = {}
  }
  row.i18n.validationMessages['required'] = {}
  availableLanguages.value.forEach((lang: Language) => {
    row.i18n.validationMessages['required'][lang.code] = ''
  })
}

// ========== 弹窗按钮配置相关 ==========

/**
 * 获取所有需要配置弹窗翻译的按钮
 * 扫描主表和从表的按钮，找出有 buttonConfigType 的按钮
 */
const getDialogButtons = (): any[] => {
  const dialogButtons: any[] = []

  try {
    // 主表按钮
    if (props.buttonList && Array.isArray(props.buttonList)) {
      props.buttonList.forEach((btn: any) => {
        if (btn && btn.buttonConfigType) {
          dialogButtons.push({
            buttonCode: btn.buttonCode || '',
            buttonName: btn.buttonName || '',
            source: 'main',
            pageConfig: btn.pageConfig
          })
        }
      })
    }

    // 从表按钮
    if (props.detailTableList && Array.isArray(props.detailTableList)) {
      props.detailTableList.forEach((table: any, tableIndex: number) => {
        if (table && table.buttonList && Array.isArray(table.buttonList)) {
          table.buttonList.forEach((btn: any) => {
            if (btn && btn.buttonConfigType) {
              dialogButtons.push({
                buttonCode: btn.buttonCode || '',
                buttonName: btn.buttonName || '',
                source: `detail_${tableIndex}`,
                tableLabel: table.tableLabel,
                pageConfig: btn.pageConfig
              })
            }
          })
        }
      })
    }
  } catch (error) {
    console.error('[I18nConfigDialog] getDialogButtons error:', error)
  }

  return dialogButtons
}

/**
 * 弹窗按钮选项列表（用于下拉选择）
 */
const dialogButtonOptions = computed(() => {
  try {
    const buttons = getDialogButtons()
    return buttons.map(btn => ({
      value: btn.buttonCode,
      label: btn.source === 'main'
        ? `主表按钮 > ${btn.buttonName || ''}`
        : `${btn.tableLabel || '从表'} > ${btn.buttonName || ''}`,
      data: btn
    }))
  } catch (error) {
    console.error('[I18nConfigDialog] dialogButtonOptions error:', error)
    return []
  }
})

/**
 * 加载选中按钮的弹窗翻译配置
 */
const loadSelectedButtonTranslations = () => {
  if (!selectedDialogButton.value) return

  try {
    const buttonCode = selectedDialogButton.value
    const buttonI18n = i18nConfig.value.buttons?.[buttonCode]

    // 加载已保存的翻译配置
    currentDialogConfig.value = {
      pageTitle: buttonI18n?.dialogConfig?.pageTitle || {},
      columns: buttonI18n?.dialogConfig?.columns || {},
      buttons: buttonI18n?.dialogConfig?.buttons || {},
      filters: buttonI18n?.dialogConfig?.filters || {},
      detailTables: buttonI18n?.dialogConfig?.detailTables || {}
    }

    // 从 pageConfig 获取可用的列和按钮列表
    const selectedBtnData = getDialogButtons().find(b => b.buttonCode === buttonCode)
    if (selectedBtnData?.pageConfig) {
      availableColumns.value = selectedBtnData.pageConfig.columnList || []
      availableButtons.value = selectedBtnData.pageConfig.buttonList || []

      // 如果是主从表或树表关联页面，加载从表配置
      const pageType = selectedBtnData.pageConfig.pageType
      if (pageType === 'master_detail' || pageType === 'tree_table' || pageType === 'tree_flow') {
        availableDetailTables.value = selectedBtnData.pageConfig.detailTables || []
      } else {
        availableDetailTables.value = []
      }
    } else {
      availableColumns.value = []
      availableButtons.value = []
      availableDetailTables.value = []
    }

    // 确保当前语言的键存在
    ensureDialogLocaleKeys(currentLocale.value)
  } catch (error) {
    console.error('[I18nConfigDialog] loadSelectedButtonTranslations error:', error)
  }
}

/**
 * 确保弹窗配置的语言键存在
 */
const ensureDialogLocaleKeys = (locale: string) => {
  try {
    // 页面标题
    if (!currentDialogConfig.value.pageTitle) {
      currentDialogConfig.value.pageTitle = {}
    }
    if (!currentDialogConfig.value.pageTitle[locale]) {
      currentDialogConfig.value.pageTitle[locale] = ''
    }

    // 列配置
    if (availableColumns.value && Array.isArray(availableColumns.value)) {
      availableColumns.value.forEach((col: any) => {
        if (col && col.field) {
          if (!currentDialogConfig.value.columns[col.field]) {
            currentDialogConfig.value.columns[col.field] = { label: {} }
          }
          if (!currentDialogConfig.value.columns[col.field].label) {
            currentDialogConfig.value.columns[col.field].label = {}
          }
          if (!currentDialogConfig.value.columns[col.field].label[locale]) {
            currentDialogConfig.value.columns[col.field].label[locale] = ''
          }
        }
      })
    }

    // 按钮配置
    if (availableButtons.value && Array.isArray(availableButtons.value)) {
      availableButtons.value.forEach((btn: any) => {
        if (btn && btn.buttonCode) {
          if (!currentDialogConfig.value.buttons[btn.buttonCode]) {
            currentDialogConfig.value.buttons[btn.buttonCode] = { label: {} }
          }
          if (!currentDialogConfig.value.buttons[btn.buttonCode].label) {
            currentDialogConfig.value.buttons[btn.buttonCode].label = {}
          }
          if (!currentDialogConfig.value.buttons[btn.buttonCode].label[locale]) {
            currentDialogConfig.value.buttons[btn.buttonCode].label[locale] = ''
          }
        }
      })
    }

    // 从表配置
    if (availableDetailTables.value && Array.isArray(availableDetailTables.value)) {
      availableDetailTables.value.forEach((dt: any, dtIndex: number) => {
        const tableKey = `detail_${dtIndex}`

        if (!currentDialogConfig.value.detailTables) {
          currentDialogConfig.value.detailTables = {}
        }
        if (!currentDialogConfig.value.detailTables[tableKey]) {
          currentDialogConfig.value.detailTables[tableKey] = {
            tableLabel: {}, columns: {}, buttons: {}
          }
        }

        const tableI18n = currentDialogConfig.value.detailTables[tableKey]

        // 从表标签
        if (!tableI18n.tableLabel) tableI18n.tableLabel = {}
        if (!tableI18n.tableLabel[locale]) tableI18n.tableLabel[locale] = ''

        // 从表列配置
        if (dt.columnList && Array.isArray(dt.columnList)) {
          dt.columnList.forEach((col: any) => {
            if (col && col.field) {
              if (!tableI18n.columns[col.field]) {
                tableI18n.columns[col.field] = { label: {} }
              }
              if (!tableI18n.columns[col.field].label) {
                tableI18n.columns[col.field].label = {}
              }
              if (!tableI18n.columns[col.field].label[locale]) {
                tableI18n.columns[col.field].label[locale] = ''
              }
            }
          })
        }

        // 从表按钮配置
        if (dt.buttonList && Array.isArray(dt.buttonList)) {
          dt.buttonList.forEach((btn: any) => {
            if (btn && btn.buttonCode) {
              if (!tableI18n.buttons[btn.buttonCode]) {
                tableI18n.buttons[btn.buttonCode] = { label: {} }
              }
              if (!tableI18n.buttons[btn.buttonCode].label) {
                tableI18n.buttons[btn.buttonCode].label = {}
              }
              if (!tableI18n.buttons[btn.buttonCode].label[locale]) {
                tableI18n.buttons[btn.buttonCode].label[locale] = ''
              }
            }
          })
        }
      })
    }
  } catch (error) {
    console.error('[I18nConfigDialog] ensureDialogLocaleKeys error:', error)
  }
}

/**
 * 更新弹窗标题
 */
const updateDialogTitle = (value: string) => {
  if (!currentDialogConfig.value.pageTitle) {
    currentDialogConfig.value.pageTitle = {}
  }
  currentDialogConfig.value.pageTitle[currentLocale.value] = value
}

/**
 * 更新列标签
 */
const updateColumnLabel = (field: string, value: any) => {
  if (!currentDialogConfig.value.columns[field]) {
    currentDialogConfig.value.columns[field] = { label: {} }
  }
  if (!currentDialogConfig.value.columns[field].label) {
    currentDialogConfig.value.columns[field].label = {}
  }
  currentDialogConfig.value.columns[field].label[currentLocale.value] = value
}

/**
 * 更新按钮标签
 */
const updateButtonLabel = (buttonCode: string, value: any) => {
  if (!currentDialogConfig.value.buttons[buttonCode]) {
    currentDialogConfig.value.buttons[buttonCode] = { label: {} }
  }
  if (!currentDialogConfig.value.buttons[buttonCode].label) {
    currentDialogConfig.value.buttons[buttonCode].label = {}
  }
  currentDialogConfig.value.buttons[buttonCode].label[currentLocale.value] = value
}

/**
 * 更新从表标签
 */
const updateDetailTableLabel = (tableKey: string, value: string) => {
  if (!currentDialogConfig.value.detailTables) {
    currentDialogConfig.value.detailTables = {}
  }
  if (!currentDialogConfig.value.detailTables[tableKey]) {
    currentDialogConfig.value.detailTables[tableKey] = {
      tableLabel: {}, columns: {}, buttons: {}
    }
  }
  if (!currentDialogConfig.value.detailTables[tableKey].tableLabel) {
    currentDialogConfig.value.detailTables[tableKey].tableLabel = {}
  }
  currentDialogConfig.value.detailTables[tableKey].tableLabel[currentLocale.value] = value
}

/**
 * 更新从表列标签
 */
const updateDetailTableColumnLabel = (tableKey: string, field: string, value: string) => {
  if (!currentDialogConfig.value.detailTables) {
    currentDialogConfig.value.detailTables = {}
  }
  if (!currentDialogConfig.value.detailTables[tableKey]) {
    currentDialogConfig.value.detailTables[tableKey] = {
      tableLabel: {}, columns: {}, buttons: {}
    }
  }
  if (!currentDialogConfig.value.detailTables[tableKey].columns[field]) {
    currentDialogConfig.value.detailTables[tableKey].columns[field] = { label: {} }
  }
  if (!currentDialogConfig.value.detailTables[tableKey].columns[field].label) {
    currentDialogConfig.value.detailTables[tableKey].columns[field].label = {}
  }
  currentDialogConfig.value.detailTables[tableKey].columns[field].label[currentLocale.value] = value
}

/**
 * 更新从表按钮标签
 */
const updateDetailTableButtonLabel = (tableKey: string, buttonCode: string, value: string) => {
  if (!currentDialogConfig.value.detailTables) {
    currentDialogConfig.value.detailTables = {}
  }
  if (!currentDialogConfig.value.detailTables[tableKey]) {
    currentDialogConfig.value.detailTables[tableKey] = {
      tableLabel: {}, columns: {}, buttons: {}
    }
  }
  if (!currentDialogConfig.value.detailTables[tableKey].buttons[buttonCode]) {
    currentDialogConfig.value.detailTables[tableKey].buttons[buttonCode] = { label: {} }
  }
  if (!currentDialogConfig.value.detailTables[tableKey].buttons[buttonCode].label) {
    currentDialogConfig.value.detailTables[tableKey].buttons[buttonCode].label = {}
  }
  currentDialogConfig.value.detailTables[tableKey].buttons[buttonCode].label[currentLocale.value] = value
}

/**
 * 保存当前弹窗按钮的翻译配置到 i18nConfig
 */
const saveCurrentDialogTranslations = () => {
  if (!selectedDialogButton.value) return

  const buttonCode = selectedDialogButton.value
  if (!i18nConfig.value.buttons) {
    i18nConfig.value.buttons = {}
  }
  if (!i18nConfig.value.buttons[buttonCode]) {
    i18nConfig.value.buttons[buttonCode] = {}
  }
  i18nConfig.value.buttons[buttonCode].dialogConfig = currentDialogConfig.value
}

// 监听弹窗按钮选择变化
watch(selectedDialogButton, () => {
  loadSelectedButtonTranslations()
})

// 监听语言切换，确保语言键存在
watch(currentLocale, (newLocale) => {
  if (selectedDialogButton.value) {
    ensureDialogLocaleKeys(newLocale)
  }
})

// 保存
const handleSave = () => {
  // 保存当前弹窗按钮的翻译配置
  if (selectedDialogButton.value) {
    saveCurrentDialogTranslations()
  }

  // 清理空值
  const cleanedConfig = cleanEmptyValues(i18nConfig.value)

  try {
    // 压缩JSON存储，去掉空格和换行符节省空间
    const i18nJson = JSON.stringify(cleanedConfig)
    emit('save', i18nJson)
    handleClose()
  } catch (e) {
    showFailure(e, sysText('保存失败'))
  }
}

// 清理空值
const cleanEmptyValues = (obj: any): any => {
  if (Array.isArray(obj)) {
    return obj.map(cleanEmptyValues).filter(item => {
      if (typeof item === 'object' && item !== null) {
        return Object.keys(item).length > 0
      }
      return item !== null && item !== undefined && item !== ''
    })
  }

  if (typeof obj === 'object' && obj !== null) {
    const cleaned: any = {}
    Object.keys(obj).forEach(key => {
      const value = cleanEmptyValues(obj[key])
      if (typeof value === 'object' && value !== null) {
        if (Object.keys(value).length > 0) {
          cleaned[key] = value
        }
      } else if (value !== null && value !== undefined && value !== '') {
        cleaned[key] = value
      }
    })
    return cleaned
  }

  return obj
}

const handleClose = () => {
  visible.value = false
}
</script>

<style scoped lang="scss">
.i18n-config-container {
  min-height: 400px;

  .language-selector {
    margin-bottom: 20px;
    padding: 12px;
    background: #f5f7fa;
    border-radius: 4px;

    .label-text {
      font-weight: 500;
      color: #606266;
    }
  }

  .config-tabs {
    :deep(.el-tab-pane) {
      padding: 16px;
    }
  }

  .validation-messages {
    .validation-item {
      display: flex;
      align-items: center;
      gap: 8px;
      margin-bottom: 8px;

      .el-tag {
        flex-shrink: 0;
        width: 80px;
      }

      .el-input {
        flex: 1;
      }
    }
  }

  .detail-table-config {
    padding: 16px;
    background: #f9f9f9;
    border-radius: 4px;

    .subsection-title {
      margin: 16px 0 8px;
      font-weight: 500;
      color: #606266;
    }
  }

  .dialog-button-config {
    padding: 16px;
    background: #f9f9f9;
    border-radius: 4px;

    .config-section {
      margin-bottom: 24px;

      &:last-child {
        margin-bottom: 0;
      }

      h4 {
        margin: 0 0 12px;
        font-weight: 500;
        color: #303133;
        font-size: 14px;
      }
    }
  }
}
</style>
