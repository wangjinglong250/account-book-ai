/** 后端返回的导航菜单，支持两级结构 */
export interface MenuItem {
  id: string
  parentId: string
  code: string
  name: string
  path: string
  icon: string
  sortOrder: number
  children: MenuItem[]
}
