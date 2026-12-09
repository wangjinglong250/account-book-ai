<script setup lang="ts">
import { Cell as VanCell, CellGroup as VanCellGroup, showToast } from 'vant'
import AppMenuButton from '../components/AppMenuButton.vue'
import '../styles/page.css'

function clearLocalCache() {
  try {
    localStorage.clear()
    sessionStorage.clear()
    showToast('本地缓存已清除')
  } catch {
    showToast('清除失败，请稍后重试')
  }
}
</script>

<template>
  <main class="page">
    <header class="page-header">
      <AppMenuButton />
      <h1>系统设置</h1>
    </header>

    <section class="page-card">
      <VanCellGroup inset title="通用">
        <VanCell title="版本信息" value="v0.1.0" />
        <VanCell title="清除本地缓存" is-link @click="clearLocalCache" />
      </VanCellGroup>
    </section>

    <p class="page-note">更多设置项将在后续版本开放</p>
  </main>
</template>
