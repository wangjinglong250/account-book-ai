import { request } from './http'
import type { MenuItem } from '../types/menu'

/** 获取当前可见菜单，需登录 */
export function getMenus() {
  return request<MenuItem[]>('/menus')
}
