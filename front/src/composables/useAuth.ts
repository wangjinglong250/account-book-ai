import { computed, reactive, readonly } from 'vue'
import * as authApi from '../api/auth'
import { clearCsrfToken, fetchCsrfToken, isApiError } from '../api/http'
import type { AuthUser, LoginPayload, RegisterPayload } from '../types/auth'

interface AuthState {
  user: AuthUser | null
  /** 是否已向后端确认过登录状态 */
  initialized: boolean
}

// 模块级单例状态，所有组件共享
const state = reactive<AuthState>({
  user: null,
  initialized: false,
})

let mePromise: Promise<AuthUser | null> | null = null

/** 认证状态变化后令牌会更新，丢弃旧令牌并预取新令牌 */
async function refreshCsrf() {
  clearCsrfToken()
  try {
    await fetchCsrfToken(true)
  } catch {
    // 预取失败不影响主流程，下次 POST 时会再次获取
  }
}

/** 查询当前用户；401 视为未登录，并发调用共用同一个请求 */
function fetchMe(): Promise<AuthUser | null> {
  if (mePromise) return mePromise
  mePromise = (async () => {
    try {
      state.user = await authApi.getMe()
    } catch (error) {
      if (isApiError(error) && error.status === 401) {
        state.user = null
      } else {
        throw error
      }
    } finally {
      state.initialized = true
      mePromise = null
    }
    return state.user
  })()
  return mePromise
}

async function login(payload: LoginPayload) {
  state.user = await authApi.login(payload)
  state.initialized = true
  await refreshCsrf()
  return state.user
}

async function register(payload: RegisterPayload) {
  state.user = await authApi.register(payload)
  state.initialized = true
  await refreshCsrf()
  return state.user
}

async function logout() {
  try {
    await authApi.logout()
  } finally {
    // 无论后端是否成功，前端都清空登录状态
    clearAuth()
    await refreshCsrf()
  }
}

/** 本地清空登录状态（如接口返回 401 时） */
function clearAuth() {
  state.user = null
  state.initialized = true
}

export function useAuth() {
  return {
    state: readonly(state),
    user: computed(() => state.user),
    isLoggedIn: computed(() => state.user !== null),
    fetchMe,
    login,
    register,
    logout,
    clearAuth,
  }
}
