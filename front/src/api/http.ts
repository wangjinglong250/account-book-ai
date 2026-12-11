import type { ApiErrorBody } from '../types/auth'

/** 认证相关请求统一走相对路径，开发环境由 Vite 代理转发，保证同源 */
const API_PREFIX = '/api'
const TOKEN_STORAGE_KEY = 'account-book-token'

/** 带错误码、提示信息和 HTTP 状态码的请求错误 */
export class ApiError extends Error {
  readonly code: string
  readonly status: number

  constructor(code: string, message: string, status: number) {
    super(message)
    this.name = 'ApiError'
    this.code = code
    this.status = status
  }
}

export function isApiError(error: unknown): error is ApiError {
  return error instanceof ApiError
}

// undefined 表示尚未从本地存储读取，null 表示确实没有令牌
let authToken: string | null | undefined

function buildUrl(path: string) {
  return `${API_PREFIX}${path.startsWith('/') ? path : `/${path}`}`
}

/** 读取访问令牌，首次调用时从 localStorage 恢复，刷新页面后仍保持登录 */
export function getAuthToken(): string | null {
  if (authToken === undefined) {
    try {
      authToken = localStorage.getItem(TOKEN_STORAGE_KEY)
    } catch {
      authToken = null
    }
  }
  return authToken
}

/** 保存访问令牌 */
export function setAuthToken(token: string) {
  authToken = token
  try {
    localStorage.setItem(TOKEN_STORAGE_KEY, token)
  } catch {
    // 隐私模式等场景无法持久化，仅保留内存中的令牌
  }
}

/** 清除访问令牌（退出登录或令牌失效） */
export function clearAuthToken() {
  authToken = null
  try {
    localStorage.removeItem(TOKEN_STORAGE_KEY)
  } catch {
    // 忽略存储异常
  }
}

/** 令牌失效时的回调，由应用入口注册（避免 http 层直接依赖路由） */
let unauthorizedHandler: (() => void) | null = null

export function setUnauthorizedHandler(handler: () => void) {
  unauthorizedHandler = handler
}

/** 登录、注册返回的 401 表示账号或密码错误，不能当作令牌失效处理；退出接口由调用方自行跳转 */
function isAuthEntryRequest(path: string) {
  const normalized = path.startsWith('/') ? path : `/${path}`
  return normalized === '/auth/login' || normalized === '/auth/register' || normalized === '/auth/logout'
}

/** 接口返回 401：清除本地令牌并通知上层跳转登录 */
function handleUnauthorized(path: string) {
  if (isAuthEntryRequest(path) || !getAuthToken()) return
  clearAuthToken()
  unauthorizedHandler?.()
}

/** 解析错误响应，尽量取出后端返回的 code/message */
async function toApiError(response: Response): Promise<ApiError> {
  let body: Partial<ApiErrorBody> = {}
  try {
    body = (await response.json()) as Partial<ApiErrorBody>
  } catch {
    // 响应体不是 JSON 时使用默认提示
  }
  return new ApiError(
    body.code || 'UNKNOWN_ERROR',
    body.message || `请求失败（HTTP ${response.status}）`,
    response.status,
  )
}

/** 发起 fetch，网络异常统一转换为 ApiError */
async function rawFetch(url: string, init: RequestInit) {
  try {
    return await fetch(url, init)
  } catch {
    throw new ApiError('NETWORK_ERROR', '网络异常，请稍后重试', 0)
  }
}

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  body?: unknown
}

/** 通用请求方法：自动附加 Bearer 令牌 */
export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const method = options.method ?? 'GET'
  const headers: Record<string, string> = { Accept: 'application/json' }
  if (options.body !== undefined) headers['Content-Type'] = 'application/json'

  const token = getAuthToken()
  if (token) headers.Authorization = `Bearer ${token}`

  const response = await rawFetch(buildUrl(path), {
    method,
    headers,
    body: options.body === undefined ? undefined : JSON.stringify(options.body),
  })

  if (!response.ok) {
    const error = await toApiError(response)
    if (error.status === 401) handleUnauthorized(path)
    throw error
  }

  if (response.status === 204) return undefined as T
  const text = await response.text()
  return (text ? JSON.parse(text) : undefined) as T
}
