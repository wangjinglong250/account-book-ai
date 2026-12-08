import type { ApiErrorBody, CsrfToken } from '../types/auth'

/** 认证相关请求统一走相对路径，开发环境由 Vite 代理转发，保证同源 */
const API_PREFIX = '/api'
const CSRF_PATH = '/auth/csrf'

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

let csrfToken: CsrfToken | null = null
let csrfPromise: Promise<CsrfToken> | null = null

function buildUrl(path: string) {
  return `${API_PREFIX}${path.startsWith('/') ? path : `/${path}`}`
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
    return await fetch(url, { ...init, credentials: 'include' })
  } catch {
    throw new ApiError('NETWORK_ERROR', '网络异常，请稍后重试', 0)
  }
}

/** 获取 CSRF 令牌；force 为 true 时忽略缓存重新获取，并发调用共用同一个请求 */
export function fetchCsrfToken(force = false): Promise<CsrfToken> {
  if (!force && csrfToken) return Promise.resolve(csrfToken)
  if (!force && csrfPromise) return csrfPromise

  const promise = (async () => {
    const response = await rawFetch(buildUrl(CSRF_PATH), {
      method: 'GET',
      headers: { Accept: 'application/json' },
    })
    if (!response.ok) throw await toApiError(response)
    const token = (await response.json()) as CsrfToken
    csrfToken = token
    return token
  })()

  csrfPromise = promise
  promise
    .catch(() => {
      // 失败时由调用方处理，这里仅避免未处理的 Promise 拒绝
    })
    .finally(() => {
      if (csrfPromise === promise) csrfPromise = null
    })
  return promise
}

/** 清空缓存的 CSRF 令牌（登录、注册、退出后令牌会变化） */
export function clearCsrfToken() {
  csrfToken = null
}

/** 返回可附加到请求上的 CSRF 头，获取失败时返回空对象 */
export async function getCsrfHeaders(): Promise<Record<string, string>> {
  try {
    const { headerName, token } = await fetchCsrfToken()
    return { [headerName]: token }
  } catch {
    return {}
  }
}

export interface RequestOptions {
  method?: 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE'
  body?: unknown
}

/** 通用请求方法：自动附加 CSRF 头，CSRF 失效时刷新令牌重试一次 */
export async function request<T>(path: string, options: RequestOptions = {}): Promise<T> {
  const method = options.method ?? 'GET'
  const needCsrf = method !== 'GET'

  async function send(forceCsrf: boolean) {
    const headers: Record<string, string> = { Accept: 'application/json' }
    if (options.body !== undefined) headers['Content-Type'] = 'application/json'
    if (needCsrf) {
      const { headerName, token } = await fetchCsrfToken(forceCsrf)
      headers[headerName] = token
    }
    return rawFetch(buildUrl(path), {
      method,
      headers,
      body: options.body === undefined ? undefined : JSON.stringify(options.body),
    })
  }

  let response = await send(false)
  if (!response.ok) {
    let error = await toApiError(response)
    // CSRF 令牌失效：强制刷新后重试一次
    if (needCsrf && error.status === 403 && error.code === 'CSRF_INVALID') {
      response = await send(true)
      if (!response.ok) error = await toApiError(response)
    }
    if (!response.ok) throw error
  }

  if (response.status === 204) return undefined as T
  const text = await response.text()
  return (text ? JSON.parse(text) : undefined) as T
}
