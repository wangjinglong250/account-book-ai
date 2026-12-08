import type { FieldRule } from 'vant'

/** 登录 / 注册表单共用校验规则 */
export const mobileRules: FieldRule[] = [
  { required: true, message: '请输入手机号' },
  { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确' },
]

export const userNameRules: FieldRule[] = [
  { required: true, message: '请输入用户名' },
  { pattern: /^[A-Za-z0-9_\u4e00-\u9fa5]{2,32}$/, message: '用户名为 2-32 位字母、数字、下划线或中文' },
]

export const passwordRules: FieldRule[] = [
  { required: true, message: '请输入密码' },
  { validator: (value: string) => value.length >= 8 && value.length <= 64, message: '密码长度为 8-64 位' },
]

export const captchaRules: FieldRule[] = [
  { required: true, message: '请输入验证码' },
  { pattern: /^-?\d+$/, message: '验证码答案须为整数' },
]
