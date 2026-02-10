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

  /**
   * 连接WebSocket
   */
  connect(config: WebSocketConfig = {}): Promise<void> {
    return new Promise((resolve, reject) => {
      try {
        const token = config.token || localStorage.getItem('token') || ''
        const wsUrl = config.url || `${import.meta.env.VITE_API_URL || 'http://localhost:8080'}/ws/notifications`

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
            // 只在开发环境输出调试信息
            if (import.meta.env.DEV) {
              console.log('[WebSocket STOMP]', str)
            }
          },
          onConnect: () => {
            console.log('[WebSocket] Connected successfully')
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
    if (!this.client || !this.client.connected) {
      console.warn('WebSocket not connected')
      return () => {}
    }

    const subscription = this.client.subscribe(destination, (message) => {
      try {
        const body = JSON.parse(message.body)
        callback(body)
      } catch (error) {
        // 如果解析失败，直接返回原始body
        callback(message.body)
      }
    })

    // 保存订阅以便后续清理
    this.subscriptions.set(destination, subscription)

    // 返回取消订阅函数
    return () => {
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
