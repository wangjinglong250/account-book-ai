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

export interface SendMessagePayload {
  question: string
}

export interface ChatSession {
  id: string
  title: string
}

export interface ChatHistoryMessage {
  id: string
  role: MessageRole
  content: string
  messageOrder: number
  completed: boolean
  createdAt: string
}

export interface ChatSessionHistory {
  session: ChatSession
  messages: ChatHistoryMessage[]
}
