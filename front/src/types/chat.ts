export type MessageRole = 'user' | 'assistant' | 'system'

export type MessageStatus = 'sending' | 'sent' | 'failed'

export type ConnectionState =
  | 'unconfigured'
  | 'idle'
  | 'connecting'
  | 'connected'
  | 'reconnecting'
  | 'error'
  | 'closed'

export interface ChatMessage {
  id: string
  role: MessageRole
  content: string
  createdAt: string
  status: MessageStatus
  clientMessageId?: string
}

export interface SseMessagePayload {
  id?: string
  role?: MessageRole
  content: string
  createdAt?: string
  clientMessageId?: string
}

export interface SendMessagePayload {
  content: string
  clientMessageId: string
}
