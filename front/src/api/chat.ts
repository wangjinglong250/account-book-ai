import { request } from './http'
import type { ChatSessionHistory } from '../types/chat'

interface ApiResult<T> {
  code: number
  message: string
  data: T
}

/** 获取或创建当前用户的唯一会话，并返回最近 50 轮对话 */
export async function getOrCreateChatSession() {
  const result = await request<ApiResult<ChatSessionHistory>>('/ams-chat/sessions', { method: 'POST' })
  return result.data
}
