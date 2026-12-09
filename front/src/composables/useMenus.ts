import { ref } from 'vue'
import * as menuApi from '../api/menu'
import type { MenuItem } from '../types/menu'

/** 模块级共享状态：菜单只加载一次，抽屉与页面共用 */
const menus = ref<MenuItem[]>([])
const loaded = ref(false)

let loadingPromise: Promise<MenuItem[]> | null = null

function loadMenus(): Promise<MenuItem[]> {
  if (loaded.value) return Promise.resolve(menus.value)
  if (loadingPromise) return loadingPromise

  loadingPromise = menuApi
    .getMenus()
    .then((items) => {
      menus.value = items
      loaded.value = true
      return items
    })
    .finally(() => {
      loadingPromise = null
    })

  return loadingPromise
}

/** 登录状态变化后清空菜单缓存 */
function resetMenus() {
  menus.value = []
  loaded.value = false
}

export function useMenus() {
  return {
    menus,
    loaded,
    loadMenus,
    resetMenus,
  }
}
