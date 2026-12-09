<script setup lang="ts">
import { onMounted } from 'vue'
import { RouterView } from 'vue-router'
import AppDrawer from '../components/AppDrawer.vue'
import { useMenus } from '../composables/useMenus'

const { loadMenus } = useMenus()

onMounted(() => {
  // 进入主框架即预加载菜单，打开抽屉时无需等待；失败由抽屉提示重试
  void loadMenus().catch(() => {})
})
</script>

<template>
  <div class="main-layout">
    <RouterView />
    <AppDrawer />
  </div>
</template>

<style scoped>
.main-layout {
  width: 100%;
  height: 100%;
}
</style>
