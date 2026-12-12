const apiBaseUrl = (import.meta.env.VITE_CHAT_API_BASE_URL ?? '').trim().replace(/\/$/, '')
const streamPath = import.meta.env.VITE_CHAT_STREAM_PATH || '/api/ams-chat/sessions/messages/stream'

export const chatConfig = {
  /** 发送消息并流式接收回答的端点，默认同源相对路径，开发环境由 Vite 代理转发 */
  streamUrl: `${apiBaseUrl}${streamPath}`,
}
