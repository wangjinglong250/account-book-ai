import { request } from './http'
import type { AuthSession, AuthUser, Captcha, LoginPayload, RegisterPayload } from '../types/auth'

/** 获取算术验证码 */
export function getCaptcha() {
  return request<Captcha>('/auth/captcha')
}

/** 注册，成功后返回访问令牌 */
export function register(payload: RegisterPayload) {
  return request<AuthSession>('/auth/register', { method: 'POST', body: payload })
}

/** 登录，成功后返回访问令牌 */
export function login(payload: LoginPayload) {
  return request<AuthSession>('/auth/login', { method: 'POST', body: payload })
}

/** 退出登录 */
export function logout() {
  return request<void>('/auth/logout', { method: 'POST' })
}

/** 获取当前登录用户，未登录时抛出 401 错误 */
export function getMe() {
  return request<AuthUser>('/auth/me')
}
