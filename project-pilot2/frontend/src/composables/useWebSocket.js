import { ref } from 'vue'
import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client/dist/sockjs'

const client = ref(null)
const connected = ref(false)
// Map<destination, { callback, stompSub }> — tracks both the user callback
// and the live STOMP subscription object so we can properly unsubscribe.
const subscriptions = new Map()

export function useWebSocket() {
  const connect = () => {
    const token = localStorage.getItem('token')
    if (!token) return
    if (client.value?.active) return

    const stompClient = new Client({
      webSocketFactory: () => new SockJS('/ws'),
      connectHeaders: { Authorization: `Bearer ${token}` },
      reconnectDelay: 5000,
      heartbeatIncoming: 10000,
      heartbeatOutgoing: 10000,
      onConnect: () => {
        connected.value = true
        // Re-subscribe after reconnect — old STOMP subs are dead, create new ones
        subscriptions.forEach((entry, dest) => {
          entry.stompSub = stompClient.subscribe(dest, message => {
            entry.callback(JSON.parse(message.body))
          })
        })
      },
      onDisconnect: () => {
        connected.value = false
      },
      onWebSocketClose: () => {
        connected.value = false
      },
      onStompError: frame => {
        const message = frame.headers?.message || ''
        if (
          message.includes('认证失败') ||
          message.includes('未认证') ||
          message.includes('未登录')
        ) {
          connected.value = false
          stompClient.deactivate()
          return
        }
        console.error('STOMP error:', message || 'unknown')
      },
    })

    stompClient.activate()
    client.value = stompClient
  }

  const subscribe = (destination, callback) => {
    // If already subscribed to this destination, unsubscribe first
    const existing = subscriptions.get(destination)
    if (existing?.stompSub) {
      existing.stompSub.unsubscribe()
    }

    const entry = { callback, stompSub: null }
    subscriptions.set(destination, entry)

    if (connected.value && client.value?.connected) {
      entry.stompSub = client.value.subscribe(destination, message => {
        callback(JSON.parse(message.body))
      })
    }
  }

  const unsubscribe = destination => {
    const entry = subscriptions.get(destination)
    if (entry?.stompSub) {
      entry.stompSub.unsubscribe()
    }
    subscriptions.delete(destination)
  }

  const disconnect = () => {
    if (client.value?.active) {
      client.value.deactivate()
    }
    client.value = null
    connected.value = false
    subscriptions.clear()
  }

  return { connected, connect, subscribe, unsubscribe, disconnect }
}
