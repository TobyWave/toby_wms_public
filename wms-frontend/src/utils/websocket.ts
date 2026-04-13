/**
 * WebSocket 工具类
 * 使用 STOMP over WebSocket 进行实时通信
 */

import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client'

export interface WebSocketConfig {
  url?: string
  token?: string
  onConnect?: () => void
  onDisconnect?: () => void
  onError?: (error: any) => void
}

export class WebSocketClient {
  private client: Client | null = null
  private subscriptions: Map<string, any> = new Map()
  private pendingSubscriptions: Array<{destination: string, callback: (message: any) => void}> = []

  /**
   * 连接WebSocket
   */
  connect(config: WebSocketConfig = {}): Promise<void> {
    return new Promise((resolve, reject) => {
      try {
        const token = config.token || localStorage.getItem('token') || ''
        // 从环境变量获取 WebSocket URL，优先使用 VITE_WS_API，否则从 VITE_API_URL 推导
        const apiUrl = import.meta.env.VITE_API_URL || ''
        const wsUrl = config.url || import.meta.env.VITE_WS_API || `${apiUrl}/ws/notifications`

        console.log('[WebSocket] Connecting to:', wsUrl)

        this.client = new Client({
          webSocketFactory: () => {
            try {
              return new SockJS(wsUrl)
            } catch (e) {
              console.error('[WebSocket] Failed to create SockJS instance:', e)
              throw e
            }
          },
          connectHeaders: {
            Authorization: `Bearer ${token}`
          },
          reconnectDelay: 5000,
          heartbeatIncoming: 4000,
          heartbeatOutgoing: 4000,
          debug: (str) => {
            // 始终输出 STOMP 协议调试信息，用于诊断消息传递问题
            console.log('[WebSocket STOMP]', str)
          },
          onConnect: () => {
            console.log('[WebSocket] Connected successfully')

            // 处理待订阅列表
            if (this.pendingSubscriptions.length > 0) {
              console.log(`[WebSocket] Processing ${this.pendingSubscriptions.length} pending subscriptions`)
              const pending = [...this.pendingSubscriptions]
              this.pendingSubscriptions = []
              pending.forEach(({ destination, callback }) => {
                this.subscribe(destination, callback)
              })
            }

            config.onConnect?.()
            resolve()
          },
          onDisconnect: () => {
            console.log('[WebSocket] Disconnected')
            config.onDisconnect?.()
          },
          onStompError: (frame) => {
            console.error('[WebSocket] STOMP error:', frame)
            config.onError?.(frame)
          },
          onWebSocketError: (error) => {
            console.error('[WebSocket] Native WebSocket error:', error)
            config.onError?.(error)
            reject(error)
          },
          onWebSocketClose: (evt) => {
            console.log('[WebSocket] Connection closed:', evt)
            // 自动重连逻辑由 STOMP 客户端处理（reconnectDelay: 5000）
          }
        })

        this.client.activate()
      } catch (error) {
        console.error('[WebSocket] Failed to initialize client:', error)
        reject(error)
      }
    })
  }

  /**
   * 断开连接
   */
  disconnect(): void {
    if (this.client && this.client.connected) {
      this.client.deactivate()
      this.subscriptions.clear()
    }
  }

  /**
   * 订阅消息
   */
  subscribe(destination: string, callback: (message: any) => void): () => void {
    // 如果未连接，添加到待订阅列表
    if (!this.client || !this.client.connected) {
      console.warn(`[WebSocket] Not connected, queuing subscription to: ${destination}`)
      this.pendingSubscriptions.push({ destination, callback })
      return () => {}
    }

    console.log(`[WebSocket] ========== Subscribing to: ${destination} ==========`)
    const subscription = this.client.subscribe(destination, (message) => {
      console.log(`[WebSocket] ========== Received message from ${destination} ==========`)
      console.log('[WebSocket] Message body:', message.body)
      try {
        const body = JSON.parse(message.body)
        console.log(`[WebSocket] Parsed body:`, body)
        callback(body)
      } catch (error) {
        // 如果解析失败，直接返回原始body
        console.warn(`[WebSocket] Failed to parse message from ${destination}, using raw body:`, message.body)
        callback(message.body)
      }
    })

    // 保存订阅以便后续清理
    this.subscriptions.set(destination, subscription)
    console.log(`[WebSocket] Subscription added for: ${destination}, total subscriptions: ${this.subscriptions.size}`)
    console.log(`[WebSocket] ========== Subscription complete for ${destination} ==========`)

    // 返回取消订阅函数
    return () => {
      console.log(`[WebSocket] Unsubscribing from: ${destination}`)
      subscription.unsubscribe()
      this.subscriptions.delete(destination)
    }
  }

  /**
   * 发送消息
   */
  publish(destination: string, body: any = {}): void {
    if (!this.client || !this.client.connected) {
      console.warn('WebSocket not connected')
      return
    }

    this.client.publish({
      destination,
      body: JSON.stringify(body)
    })
  }

  /**
   * 检查连接状态
   */
  get connected(): boolean {
    return this.client?.connected || false
  }
}

// 创建默认实例
export const wsClient = new WebSocketClient()

/**
 * Dashboard WebSocket 工具
 * 用于首页大屏实时数据推送
 */
export interface DashboardWebSocketOptions {
  onOverviewUpdate?: (data: any) => void
  onInventoryUpdate?: (data: any) => void
  onInboundUpdate?: (data: any) => void
  onOutboundUpdate?: (data: any) => void
}

export class DashboardWebSocket {
  private unsubscribeFns: Array<() => void> = []

  /**
   * 订阅 Dashboard 数据更新
   */
  subscribeDashboardData(options: DashboardWebSocketOptions): void {
    // 订阅概览数据
    if (options.onOverviewUpdate) {
      const unsubscribe = wsClient.subscribe('/topic/dashboard/overview', options.onOverviewUpdate)
      this.unsubscribeFns.push(unsubscribe)
    }

    // 订阅库存数据
    if (options.onInventoryUpdate) {
      const unsubscribe = wsClient.subscribe('/topic/dashboard/inventory', options.onInventoryUpdate)
      this.unsubscribeFns.push(unsubscribe)
    }

    // 订阅入库数据
    if (options.onInboundUpdate) {
      const unsubscribe = wsClient.subscribe('/topic/dashboard/inbound', options.onInboundUpdate)
      this.unsubscribeFns.push(unsubscribe)
    }

    // 订阅出库数据
    if (options.onOutboundUpdate) {
      const unsubscribe = wsClient.subscribe('/topic/dashboard/outbound', options.onOutboundUpdate)
      this.unsubscribeFns.push(unsubscribe)
    }
  }

  /**
   * 取消所有订阅
   */
  unsubscribeAll(): void {
    this.unsubscribeFns.forEach(unsubscribe => unsubscribe())
    this.unsubscribeFns = []
  }
}

// 创建 Dashboard WebSocket 实例
export const dashboardWs = new DashboardWebSocket()
