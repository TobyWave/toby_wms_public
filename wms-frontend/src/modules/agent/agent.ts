import { inject, type InjectionKey, type Ref } from 'vue'
import request from '@/utils/request'

import type { CellColorRule } from '../system/types/menuConfig'

export interface DesignerProfile { providers: string[]; provider: string; model: string; expiresAt: number }
export interface MenuPlan {
  sql: string
  columns: { field: string; columnName?: string; colorRules?: CellColorRule[] }[]
}
// 后端统一将 long 序列化为字符串，时间戳在 JS 安全整数范围内。
export async function getProfile() {
  const profile = await request.get<DesignerProfile, DesignerProfile>('/agent/profile')
  return { ...profile, expiresAt: Number(profile.expiresAt) }
}
export const saveProfile = (provider: string, model: string, key: string) =>
  request.post<void, void>('/agent/profile', { provider, model, key })
export const clearProfile = () => request.delete<void, void>('/agent/profile')
export const listTables = () => request.get<string[], string[]>('/agent/tables')
import type { FilterResponse } from './queryAssistant'
export const proposeFilters = (menuId: string, prompt: string) =>
  request.post<FilterResponse, FilterResponse>('/agent/filters', { menuId, prompt }, { timeout: 50000 })
export const getFields = (table: string) => request.get<string[], string[]>('/agent/fields', { params: { table } })
export const generatePlan = (prompt: string, context: string, table: string, version = 0) =>
  request.post<MenuPlan, MenuPlan>('/agent/plan', { prompt, context, table, version }, { timeout: 50000 })

export interface Capabilities { version: number; personal: boolean; designer: boolean; copilot: boolean }
export const agentKey: InjectionKey<{
  features: Ref<Capabilities>
  open: (question: string, summary?: string) => void
}> = Symbol('agent')
export const useAgent = () => inject(agentKey, null)
export async function capabilities() {
  const features = await request.get<Capabilities, Capabilities>('/agent/capabilities')
  return { ...features, version: Number(features.version || 0) }
}
export const generate = (action: 'draft' | 'ask', prompt: string, context: string, version = 0) =>
  request.post<string, string>('/agent/' + action, { prompt, context, version }, { timeout: 50000 })
