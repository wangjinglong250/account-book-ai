<script setup lang="ts">
import { Icon as VanIcon } from 'vant'
import { useDrawer } from '../composables/useDrawer'

const { open } = useDrawer()
</script>

<template>
  <button type="button" class="menu-button" aria-label="打开菜单" @click="open">
    <VanIcon name="wap-nav" size="20" />
  </button>
</template>

<style scoped>
.menu-button {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  padding: 0;
  border: 0;
  border-radius: 9px;
  color: inherit;
  background: transparent;
  cursor: pointer;
}

.menu-button:active {
  background: rgb(0 0 0 / 6%);
}
</style>
