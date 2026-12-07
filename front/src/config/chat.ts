const apiBaseUrl = (import.meta.env.VITE_CHAT_API_BASE_URL ?? '').trim().replace(/\/$/, '')
const ssePath = import.meta.env.VITE_CHAT_SSE_PATH || '/api/chat/events'
const sendPath = import.meta.env.VITE_CHAT_SEND_PATH || '/api/chat/messages'

function buildUrl(path: string) {
  if (!apiBaseUrl) return ''
  return `${apiBaseUrl}${path.startsWith('/') ? path : `/${path}`}`
}

export const chatConfig = {
  isConfigured: Boolean(apiBaseUrl),
  sseUrl: buildUrl(ssePath),
  sendUrl: buildUrl(sendPath),
  withCredentials: import.meta.env.VITE_CHAT_WITH_CREDENTIALS === 'true',
}
