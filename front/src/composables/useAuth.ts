import { computed, reactive, readonly } from 'vue'
import * as authApi from '../api/auth'
import { clearAuthToken, getAuthToken, isApiError, setAuthToken } from '../api/http'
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

/** 查询当前用户；没有令牌或返回 401 时视为未登录，并发调用共用同一个请求 */
function fetchMe(): Promise<AuthUser | null> {
  if (mePromise) return mePromise

  if (!getAuthToken()) {
    state.user = null
    state.initialized = true
    return Promise.resolve(null)
  }

  mePromise = (async () => {
    try {
      state.user = await authApi.getMe()
    } catch (error) {
      if (isApiError(error) && error.status === 401) {
        // 令牌已过期或被注销，清除本地令牌
        clearAuthToken()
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
  const session = await authApi.login(payload)
  setAuthToken(session.token)
  state.user = session.user
  state.initialized = true
  return state.user
}

async function register(payload: RegisterPayload) {
  const session = await authApi.register(payload)
  setAuthToken(session.token)
  state.user = session.user
  state.initialized = true
  return state.user
}

async function logout() {
  try {
    await authApi.logout()
  } finally {
    // 无论后端是否成功，前端都清空登录状态
    clearAuth()
  }
}

/** 本地清空登录状态与令牌（如接口返回 401 时） */
function clearAuth() {
  clearAuthToken()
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
