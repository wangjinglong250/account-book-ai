/** 当前登录用户 */
export interface AuthUser {
  id: string
  userName: string
  mobile: string
}

/** 登录/注册成功后的会话：访问令牌与用户信息 */
export interface AuthSession {
  token: string
  user: AuthUser
}

/** 算术验证码 */
export interface Captcha {
  captchaId: string
  question: string
  expiresInSeconds: number
}

/** 登录请求体 */
export interface LoginPayload {
  mobile: string
  password: string
  captchaId: string
  captchaAnswer: string
}

/** 注册请求体 */
export interface RegisterPayload {
  userName: string
  mobile: string
  password: string
  confirmPassword: string
  captchaId: string
  captchaAnswer: string
}

/** 后端统一错误码 */
export type ApiErrorCode =
  | 'VALIDATION_ERROR'
  | 'CAPTCHA_INVALID'
  | 'USER_EXISTS'
  | 'BAD_CREDENTIALS'
  | 'UNAUTHORIZED'
  | 'NETWORK_ERROR'
  | 'UNKNOWN_ERROR'

/** 后端错误响应体 */
export interface ApiErrorBody {
  code: string
  message: string
}
