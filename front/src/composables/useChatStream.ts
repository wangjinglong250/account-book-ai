import { onBeforeUnmount, readonly, ref } from 'vue'
import { getAuthToken } from '../api/http'
import { chatConfig } from '../config/chat'
import type {
  ChatMessage,
  ConnectionState,
  MessageRole,
  SendMessagePayload,
  SseMessagePayload,
} from '../types/chat'

const validRoles: MessageRole[] = ['user', 'assistant', 'system']

function createId(prefix: string) {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 9)}`
}

export function useChatStream() {
  const messages = ref<ChatMessage[]>([])
  const connectionState = ref<ConnectionState>(chatConfig.isConfigured ? 'idle' : 'unconfigured')
  const connectionError = ref('')
  let eventSource: EventSource | null = null
  const receivedIds = new Set<string>()

  function appendIncomingMessage(payload: SseMessagePayload) {
    const content = payload.content?.trim()
    if (!content) return

    const id = payload.id || createId('server')
    if (receivedIds.has(id)) return
    receivedIds.add(id)

    messages.value.push({
      id,
      role: payload.role && validRoles.includes(payload.role) ? payload.role : 'assistant',
      content,
      createdAt: payload.createdAt || new Date().toISOString(),
      status: 'sent',
      clientMessageId: payload.clientMessageId,
    })
  }

  function handleMessage(event: MessageEvent<string>) {
    try {
      const parsed = JSON.parse(event.data) as Partial<SseMessagePayload>
      if (typeof parsed.content === 'string') {
        appendIncomingMessage(parsed as SseMessagePayload)
        return
      }
    } catch {
      // 非 JSON 数据按纯文本消息处理
    }

    appendIncomingMessage({ content: event.data, role: 'assistant' })
  }

  function connect() {
    if (!chatConfig.isConfigured) {
      connectionState.value = 'unconfigured'
      connectionError.value = '请先配置后端服务地址'
      return
    }
    if (eventSource) return

    connectionState.value = 'connecting'
    connectionError.value = ''
    eventSource = new EventSource(chatConfig.sseUrl, {
      withCredentials: chatConfig.withCredentials,
    })

    eventSource.onopen = () => {
      connectionState.value = 'connected'
      connectionError.value = ''
    }
    eventSource.onmessage = handleMessage
    eventSource.onerror = () => {
      if (!eventSource) return
      connectionState.value = eventSource.readyState === EventSource.CONNECTING ? 'reconnecting' : 'error'
      connectionError.value = '连接中断，正在尝试恢复'
    }
  }

  function disconnect() {
    if (eventSource) {
      eventSource.onopen = null
      eventSource.onmessage = null
      eventSource.onerror = null
      eventSource.close()
      eventSource = null
    }
    connectionState.value = chatConfig.isConfigured ? 'closed' : 'unconfigured'
  }

  function reconnect() {
    disconnect()
    connect()
  }

  async function sendMessage(content: string, existingMessage?: ChatMessage) {
    const text = content.trim()
    if (!text) return false

    const clientMessageId = existingMessage?.clientMessageId || createId('client')
    const messageId = existingMessage?.id || clientMessageId

    if (!existingMessage) {
      messages.value.push({
        id: messageId,
        clientMessageId,
        role: 'user',
        content: text,
        createdAt: new Date().toISOString(),
        status: 'sending',
      })
    }

    function updateStatus(status: ChatMessage['status']) {
      const target = messages.value.find((item) => item.id === messageId)
      if (target) target.status = status
    }

    updateStatus('sending')

    if (!chatConfig.isConfigured) {
      updateStatus('failed')
      connectionError.value = '后端尚未配置，消息未发送'
      return false
    }

    const payload: SendMessagePayload = { content: text, clientMessageId }
    const headers: Record<string, string> = { 'Content-Type': 'application/json' }
    const token = getAuthToken()
    if (token) headers.Authorization = `Bearer ${token}`
    try {
      const response = await fetch(chatConfig.sendUrl, {
        method: 'POST',
        headers,
        credentials: chatConfig.withCredentials ? 'include' : 'same-origin',
        body: JSON.stringify(payload),
      })
      if (response.status === 401) {
        // 登录态失效：停止重连提示，引导用户重新登录
        updateStatus('failed')
        connectionState.value = 'error'
        connectionError.value = '登录状态已失效，请重新登录'
        return false
      }
      if (!response.ok) throw new Error(`HTTP ${response.status}`)
      updateStatus('sent')
      return true
    } catch {
      updateStatus('failed')
      return false
    }
  }

  onBeforeUnmount(disconnect)

  return {
    messages: readonly(messages),
    connectionState: readonly(connectionState),
    connectionError: readonly(connectionError),
    connect,
    reconnect,
    sendMessage,
  }
}
