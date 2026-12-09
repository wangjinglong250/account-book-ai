import { ref } from 'vue'

/** 侧边抽屉的全局显示状态 */
const visible = ref(false)

export function useDrawer() {
  function open() {
    visible.value = true
  }

  function close() {
    visible.value = false
  }

  return { visible, open, close }
}
