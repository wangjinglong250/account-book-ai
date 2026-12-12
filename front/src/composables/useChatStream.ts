import { onBeforeUnmount, readonly, ref } from 'vue'
import { getAuthToken } from '../api/http'
import { chatConfig } from '../config/chat'
import type { ChatMessage, ConnectionState, SendMessagePayload } from '../types/chat'

function createId(prefix: string) {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 9)}`
}

/**
 * 后端把回答中的换行转义为字面 \n / \r 以免破坏 SSE 帧，这里解析 data 行并还原。
 */
function parseSseFrame(frame: string): string {
  return frame
    .split('\n')
    .filter((line) => line.startsWith('data:'))
    .map((line) => line.slice(5).replace(/^ /, ''))
    .join('\n')
    .replace(/\\n/g, '\n')
    .replace(/\\r/g, '\r')
}

/** 逐帧读取 SSE 流，按空行分帧，把文本片段交给回调 */
async function readSseStream(body: ReadableStream<Uint8Array>, onChunk: (text: string) => void) {
  const reader = body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''

  const drain = (isFinal = false) => {
    let index = buffer.indexOf('\n\n')
    while (index >= 0) {
      const chunk = parseSseFrame(buffer.slice(0, index))
      if (chunk) onChunk(chunk)
      buffer = buffer.slice(index + 2)
      index = buffer.indexOf('\n\n')
    }
    // 流结束时可能还有没有空行结尾的残留帧
    if (isFinal && buffer.trim()) {
      const chunk = parseSseFrame(buffer)
      if (chunk) onChunk(chunk)
      buffer = ''
    }
  }

  while (true) {
    const { done, value } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    drain()
  }
  buffer += decoder.decode()
  drain(true)
}

export function useChatStream() {
  const messages = ref<ChatMessage[]>([])
  const connectionState = ref<ConnectionState>('idle')
  const connectionError = ref('')
  const receivedIds = new Set<string>()
  /** 进行中请求的中断器；非空表示正在流式接收，用于防止并发发送与离开页面时中断 */
  let abortController: AbortController | null = null

  function connect() {
    // 后端为“发送即流式回答”的单端点，无需长连接，这里仅重置状态
    if (connectionState.value === 'connecting') return
    connectionState.value = 'idle'
    connectionError.value = ''
  }

  function disconnect() {
    abortController?.abort()
    abortController = null
    connectionState.value = 'closed'
  }

  function reconnect() {
    disconnect()
    connect()
  }

  function setHistory(history: ChatMessage[]) {
    messages.value = history
    receivedIds.clear()
    history.forEach((message) => receivedIds.add(message.id))
  }

  /**
   * 追加一条纯前端本地消息（如欢迎语），不经过 SSE、不持久化到后端。
   * 用 id 去重，避免重复插入同一条本地消息。
   */
  function appendLocalMessage(message: ChatMessage) {
    if (receivedIds.has(message.id)) return
    receivedIds.add(message.id)
    messages.value.push({ ...message })
  }

  async function sendMessage(content: string, existingMessage?: ChatMessage) {
    const text = content.trim()
    // 一次只允许一个流式请求，避免回答交错写入
    if (!text || abortController) return false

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

    function updateUserStatus(status: ChatMessage['status']) {
      const target = messages.value.find((item) => item.id === messageId)
      if (target) target.status = status
    }

    updateUserStatus('sending')

    // AI 回答占位，流式片段直接追加到这条消息上
    const answerId = createId('assistant')
    messages.value.push({
      id: answerId,
      role: 'assistant',
      content: '',
      createdAt: new Date().toISOString(),
      status: 'sending',
    })
    const findAnswer = () => messages.value.find((item) => item.id === answerId)
    const removeAnswer = () => {
      messages.value = messages.value.filter((item) => item.id !== answerId)
    }

    const payload: SendMessagePayload = { question: text }
    const headers: Record<string, string> = { 'Content-Type': 'application/json' }
    const token = getAuthToken()
    if (token) headers.Authorization = `Bearer ${token}`

    connectionState.value = 'connecting'
    connectionError.value = ''
    abortController = new AbortController()
    try {
      const response = await fetch(chatConfig.streamUrl, {
        method: 'POST',
        headers,
        body: JSON.stringify(payload),
        signal: abortController.signal,
      })
      if (response.status === 401) {
        removeAnswer()
        updateUserStatus('failed')
        connectionState.value = 'error'
        connectionError.value = '登录状态已失效，请重新登录'
        return false
      }
      if (!response.ok || !response.body) throw new Error(`HTTP ${response.status}`)

      connectionState.value = 'connected'
      // 请求已被后端受理，用户消息视为发送成功
      updateUserStatus('sent')
      await readSseStream(response.body, (chunk) => {
        const answer = findAnswer()
        if (answer) answer.content += chunk
      })

      const answer = findAnswer()
      if (answer) answer.status = 'sent'
      connectionState.value = 'idle'
      return true
    } catch (error) {
      const answer = findAnswer()
      const aborted = error instanceof DOMException && error.name === 'AbortError'
      if (answer) {
        if (answer.content) {
          // 已生成部分内容时保留，无论是中断还是失败
          answer.status = 'sent'
        } else {
          removeAnswer()
        }
      }
      if (aborted) {
        // 离开页面等主动中断：用户消息已提交，不算失败
        updateUserStatus('sent')
        connectionState.value = 'closed'
        return true
      }
      updateUserStatus('failed')
      connectionState.value = 'error'
      connectionError.value = '回答生成失败，请稍后重试'
      return false
    } finally {
      abortController = null
    }
  }

  onBeforeUnmount(disconnect)

  return {
    messages: readonly(messages),
    connectionState: readonly(connectionState),
    connectionError: readonly(connectionError),
    connect,
    reconnect,
    setHistory,
    appendLocalMessage,
    sendMessage,
  }
}
