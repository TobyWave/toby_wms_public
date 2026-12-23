import { reactive, ref, type Ref } from 'vue'
import request from '@/utils/request'

export type AgentMode = 'designer' | 'copilot'
export type AgentKind = 'cloud' | 'local'
export type AgentSource = 'env' | 'file'

export interface AgentAdminState {
  enabled: boolean
  kind: AgentKind
  url: string
  model: string
  users: string[]
  roles: string[]
  hasKey: boolean
  revision: string
  source: AgentSource
}

export interface AgentAdminWrite {
  enabled: boolean
  kind: AgentKind
  url: string
  model: string
  users: string[]
  roles: string[]
  key: string
  clearKey: boolean
  revision: string
}

export interface AdminTab {
  editingKey: boolean
  enabled: boolean
  kind: AgentKind
  url: string
  model: string
  users: string[]
  roles: string[]
  key: string
  clearKey: boolean
  hasKey: boolean
  revision: string
  source: AgentSource
  loaded: boolean
  loadError: string
  loading: boolean
  saving: boolean
  fetching: boolean
  testing: boolean
  models: string[]
  testResult: string
  dirty: boolean
  boundKind: AgentKind
  boundUrl: string
  loadSeq: number
  saveSeq: number
  modelsSeq: number
  testSeq: number
}

export interface SubmitLocation {
  protocol: string
  hostname: string
}

const MODEL_TIMEOUT = { timeout: 50000 }

export function createAdminTab(): AdminTab {
  return {
    editingKey: false,
    enabled: false,
    kind: 'cloud',
    url: '',
    model: '',
    users: [],
    roles: [],
    key: '',
    clearKey: false,
    hasKey: false,
    revision: '',
    source: 'env',
    loaded: false,
    loadError: '',
    loading: false,
    saving: false,
    fetching: false,
    testing: false,
    models: [],
    testResult: '',
    dirty: false,
    boundKind: 'cloud',
    boundUrl: '',
    loadSeq: 0,
    saveSeq: 0,
    modelsSeq: 0,
    testSeq: 0
  }
}

export function normalizeCodes(values: string[] | undefined | null): string[] {
  const seen = new Set<string>()
  const result: string[] = []
  for (const item of values || []) {
    const code = String(item ?? '').trim()
    if (!code || seen.has(code)) continue
    seen.add(code)
    result.push(code)
  }
  return result
}

export function hasAllAccounts(users: string[] | undefined | null): boolean {
  return normalizeCodes(users).includes('*')
}

export function isLoopbackHost(hostname: string): boolean {
  const host = hostname.trim().replace(/^\[|\]$/g, '').toLowerCase()
  return host === 'localhost' || host.endsWith('.localhost') || host === '127.0.0.1' || host === '::1'
}

export function canSubmitSecrets(location: SubmitLocation = currentLocation()): boolean {
  return location.protocol === 'https:' || isLoopbackHost(location.hostname)
}

export function endpointChanged(tab: Pick<AdminTab, 'kind' | 'url'>, loaded: Pick<AgentAdminState, 'kind' | 'url'>): boolean {
  return tab.kind !== loaded.kind || tab.url.trim() !== (loaded.url || '').trim()
}

export function normalizeState(raw: Partial<AgentAdminState> | null | undefined): AgentAdminState {
  return {
    enabled: !!raw?.enabled,
    kind: raw?.kind === 'local' ? 'local' : 'cloud',
    url: String(raw?.url || ''),
    model: String(raw?.model || ''),
    users: normalizeCodes(raw?.users),
    roles: normalizeCodes(raw?.roles),
    hasKey: !!raw?.hasKey,
    revision: String(raw?.revision || ''),
    source: raw?.source === 'file' ? 'file' : 'env'
  }
}

export function applyAdminState(tab: AdminTab, raw: AgentAdminState) {
  const state = normalizeState(raw)
  tab.enabled = state.enabled
  tab.kind = state.kind
  tab.url = state.url
  tab.model = state.model
  tab.users = [...state.users]
  tab.roles = [...state.roles]
  tab.hasKey = state.hasKey
  tab.revision = state.revision
  tab.source = state.source
  tab.boundKind = state.kind
  tab.boundUrl = state.url
  tab.editingKey = false
  tab.key = ''
  tab.clearKey = false
  tab.loaded = true
  tab.loadError = ''
  tab.dirty = false
  tab.testResult = ''
}

export function buildAdminWrite(tab: AdminTab, loaded: AgentAdminState): AgentAdminWrite {
  const key = tab.editingKey && !tab.clearKey ? tab.key : ''
  const changed = endpointChanged(tab, loaded)
  return {
    enabled: tab.enabled,
    kind: tab.kind,
    url: tab.url.trim(),
    model: tab.model.trim(),
    users: normalizeCodes(tab.users),
    roles: normalizeCodes(tab.roles),
    key,
    clearKey: key ? false : tab.clearKey || changed,
    revision: tab.revision || loaded.revision
  }
}

export async function getAdminSettings(mode: AgentMode) {
  return normalizeState(await request.get<AgentAdminState, AgentAdminState>('/agent/admin/' + mode))
}

export async function saveAdminSettings(mode: AgentMode, body: AgentAdminWrite) {
  return normalizeState(await request.put<AgentAdminState, AgentAdminState>('/agent/admin/' + mode, body))
}

export async function listAdminModels(mode: AgentMode, body: AgentAdminWrite) {
  const models = await request.post<string[], string[]>('/agent/admin/' + mode + '/models', body, MODEL_TIMEOUT)
  return Array.isArray(models) ? models.map(item => String(item)) : []
}

export const fetchAdminModels = listAdminModels

export async function testAdminSettings(mode: AgentMode, body: AgentAdminWrite) {
  return String(await request.post<string, string>('/agent/admin/' + mode + '/test', body, MODEL_TIMEOUT) ?? '')
}

export function createModelAdminSession(options: {
  location?: SubmitLocation
  notify?: () => void
} = {}) {
  const tabs = {
    designer: reactive(createAdminTab()),
    copilot: reactive(createAdminTab())
  }
  const servers: Record<AgentMode, AgentAdminState | null> = { designer: null, copilot: null }
  const active = ref<AgentMode>('designer')
  const location = () => options.location || currentLocation()
  const notify = options.notify || notifySettingsChanged

  function tab(mode: AgentMode) {
    return tabs[mode]
  }

  function patch(mode: AgentMode, partial: Partial<AdminTab>) {
    Object.assign(tabs[mode], partial)
    tabs[mode].dirty = true
    if ('key' in partial || 'model' in partial || 'clearKey' in partial) tabs[mode].testResult = ''
    if ('kind' in partial || 'url' in partial) {
      tabs[mode].editingKey = false
      tabs[mode].key = ''
      tabs[mode].clearKey = false
      tabs[mode].models = []
      tabs[mode].testResult = ''
    }
    if (partial.clearKey) tabs[mode].editingKey = false
    if (!tabs[mode].editingKey) tabs[mode].key = ''
  }

  function canSave(mode: AgentMode) {
    const current = tabs[mode]
    return current.loaded && !current.loadError && !current.loading && !current.saving
  }

  function requireSecure() {
    if (!canSubmitSecrets(location())) {
      throw new Error('当前页面不是 HTTPS，且不是 localhost 或回环地址，禁止提交密钥或探测模型')
    }
  }

  function loadedOf(mode: AgentMode): AgentAdminState {
    const server = servers[mode]
    if (!server || !tabs[mode].loaded || tabs[mode].loadError) {
      throw new Error('加载失败，不能覆盖保存')
    }
    return server
  }

  async function load(mode: AgentMode, force = false) {
    const current = tabs[mode]
    const seq = ++current.loadSeq
    current.loading = true
    current.loadError = ''
    const dirtyAtStart = current.dirty
    try {
      const state = await getAdminSettings(mode)
      if (seq !== current.loadSeq) return
      servers[mode] = state
      if (!force && (dirtyAtStart || current.dirty)) {
        current.hasKey = state.hasKey
        current.revision = state.revision
        current.source = state.source
        current.boundKind = state.kind
        current.boundUrl = state.url
        current.loaded = true
        current.loadError = ''
        return
      }
      applyAdminState(current, state)
    } catch (error) {
      if (seq !== current.loadSeq) return
      current.loadError = errorMessage(error, '读取模型配置失败')
    } finally {
      if (seq === current.loadSeq) current.loading = false
    }
  }

  async function loadAll() {
    await Promise.all([load('designer'), load('copilot')])
  }

  async function save(mode: AgentMode) {
    const current = tabs[mode]
    if (!canSave(mode)) throw new Error('加载失败，不能覆盖保存')
    requireSecure()
    const loaded = loadedOf(mode)
    const body = buildAdminWrite(current, loaded)
    const submittedKey = current.key
    const seq = ++current.saveSeq
    current.key = ''
    const snapshot = formSnapshot(current)
    current.saving = true
    try {
      const state = await saveAdminSettings(mode, body)
      if (seq !== current.saveSeq) return state
      servers[mode] = state
      const typedKey = current.key
      if (formSnapshot(current) === snapshot) applyAdminState(current, state)
      else {
        current.hasKey = state.hasKey
        current.revision = state.revision
        current.source = state.source
        current.boundKind = state.kind
        current.boundUrl = state.url
        current.loaded = true
        current.loadError = ''
      }
      if (typedKey) current.key = typedKey
      notify()
      return state
    } catch (error) {
      if (seq === current.saveSeq && !current.key) current.key = submittedKey
      throw error
    } finally {
      if (seq === current.saveSeq) current.saving = false
    }
  }

  async function fetchModels(mode: AgentMode) {
    const current = tabs[mode]
    requireSecure()
    const loaded = servers[mode] || snapshotAsState(current)
    const body = buildAdminWrite(current, loaded)
    const seq = ++current.modelsSeq
    const snapshot = formSnapshot(current)
    current.fetching = true
    try {
      const models = await listAdminModels(mode, body)
      if (seq !== current.modelsSeq || formSnapshot(current) !== snapshot) return
      current.models = models
      return models
    } finally {
      if (seq === current.modelsSeq) current.fetching = false
    }
  }

  async function test(mode: AgentMode) {
    const current = tabs[mode]
    requireSecure()
    const loaded = servers[mode] || snapshotAsState(current)
    const body = buildAdminWrite(current, loaded)
    const seq = ++current.testSeq
    const snapshot = formSnapshot(current)
    current.testing = true
    current.testResult = ''
    try {
      const result = await testAdminSettings(mode, body)
      if (seq !== current.testSeq || formSnapshot(current) !== snapshot) return
      current.testResult = result
      return result
    } finally {
      if (seq === current.testSeq) current.testing = false
    }
  }

  function wipeSecrets() {
    tabs.designer.key = ''
    tabs.copilot.key = ''
  }

  return {
    active: active as Ref<AgentMode>,
    tabs,
    tab,
    patch,
    canSave,
    load,
    loadAll,
    save,
    fetchModels,
    test,
    wipeSecrets
  }
}

function formSnapshot(tab: AdminTab) {
  return JSON.stringify({
    enabled: tab.enabled,
    kind: tab.kind,
    url: tab.url,
    model: tab.model,
    users: tab.users,
    roles: tab.roles,
    clearKey: tab.clearKey,
    key: tab.key
  })
}

function snapshotAsState(tab: AdminTab): AgentAdminState {
  return {
    enabled: tab.enabled,
    kind: tab.kind,
    url: tab.boundUrl || tab.url,
    model: tab.model,
    users: tab.users,
    roles: tab.roles,
    hasKey: tab.hasKey,
    revision: tab.revision,
    source: tab.source
  }
}

function currentLocation(): SubmitLocation {
  const loc = globalThis.location
  return { protocol: loc?.protocol || '', hostname: loc?.hostname || '' }
}

function notifySettingsChanged() {
  globalThis.window?.dispatchEvent(new Event('agent-settings-changed'))
}

function errorMessage(error: unknown, fallback: string) {
  return error instanceof Error && error.message ? error.message : fallback
}
