/**
 * 首页配置类型定义
 */

/**
 * 配置类型枚举
 */
export enum DashboardConfigType {
  BLANK = 'blank',           // 空白页面
  BACKGROUND = 'background', // 背景图片
  DASHBOARD = 'dashboard'    // 大屏模式
}

/**
 * 数据源类型枚举
 */
export enum DataSourceType {
  API = 'api',               // RESTful API
  WEBSOCKET = 'websocket',   // WebSocket
  STATIC = 'static'          // 静态数据
}

/**
 * 图表类型枚举
 */
export enum ChartType {
  LINE = 'line',             // 折线图
  BAR = 'bar',               // 柱状图
  PIE = 'pie',               // 饼图
  GAUGE = 'gauge',           // 仪表盘
  TABLE = 'table',           // 表格
  CARD = 'card',             // 卡片
  MAP = 'map',               // 地图
  SCATTER = 'scatter',       // 散点图
  AREA = 'area',             // 面积图
  NUMBER = 'number'          // 数字指标
}

/**
 * 布局项配置
 */
export interface LayoutItem {
  id: string
  x: number
  y: number
  w: number
  h: number
  minW?: number
  maxW?: number
  minH?: number
  maxH?: number
  isDraggable?: boolean
  isResizable?: boolean
}

/**
 * 图表配置
 */
export interface ChartConfig {
  id: string
  type: ChartType
  title: string
  layoutId: string
  dataSourceId?: string
  option: Record<string, any>  // 图表配置项
  styles?: {
    width?: string
    height?: string
    backgroundColor?: string
    borderColor?: string
    borderWidth?: number
    padding?: string | number
  }
}

/**
 * 数据源配置
 */
export interface DataSourceConfig {
  id: string
  name: string
  type: DataSourceType
  url?: string
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  headers?: Record<string, string>
  params?: Record<string, any>
  refreshInterval?: number  // 刷新间隔（秒）
  staticData?: any          // 静态数据
  isActive?: boolean
}

/**
 * 主题配置
 */
export interface ThemeConfig {
  id?: string
  name: string
  mode: 'light' | 'dark' | 'tech'
  primaryColor?: string
  backgroundColor?: string
  textColor?: string
  chartColors?: string[]
  fontSize?: {
    small?: number
    medium?: number
    large?: number
  }
}

/**
 * 首页配置
 */
export interface DashboardConfig {
  id?: number
  configName: string
  configType: DashboardConfigType
  backgroundImage?: string
  layoutConfig?: LayoutItem[]
  chartConfigs?: ChartConfig[]
  themeConfig?: ThemeConfig
  dataSources?: DataSourceConfig[]
  isDefault?: boolean
  isActive?: boolean
  createdBy?: number
  updatedBy?: number
  createdAt?: Date
  updatedAt?: Date
}

/**
 * 首页配置查询参数
 */
export interface DashboardConfigQuery {
  page?: number
  pageSize?: number
  configType?: DashboardConfigType
  isActive?: boolean
}

/**
 * 首页配置分页响应
 */
export interface DashboardConfigPageResponse {
  list: DashboardConfig[]
  total: number
  page: number
  pageSize: number
}

/**
 * WMS统计数据类型
 */
export interface WmsStatsData {
  // 概览数据
  overview?: {
    totalInventory: number
    skuCount: number
    todayInbound: number
    todayOutbound: number
    lowStockCount: number
    pendingOrders: number
  }
  // 库存数据
  inventory?: {
    categoryStats: Array<{ category: string; count: number }>
    locationStats: Array<{ location: string; usage: number }>
    trendData: Array<{ date: string; value: number }>
  }
  // 入库数据
  inbound?: {
    dailyStats: Array<{ date: string; count: number; orders: number }>
    categoryStats: Array<{ category: string; count: number }>
    supplierStats: Array<{ supplier: string; count: number }>
  }
  // 出库数据
  outbound?: {
    dailyStats: Array<{ date: string; count: number; orders: number }>
    categoryStats: Array<{ category: string; count: number }>
    customerStats: Array<{ customer: string; count: number }>
  }
}

/**
 * WebSocket消息类型
 */
export interface WebSocketMessage {
  type: 'data' | 'heartbeat' | 'error'
  channel?: string
  data?: any
  timestamp?: number
}
