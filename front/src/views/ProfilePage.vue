<script setup lang="ts">
import { computed } from 'vue'
import { Cell as VanCell, CellGroup as VanCellGroup } from 'vant'
import AppMenuButton from '../components/AppMenuButton.vue'
import { useAuth } from '../composables/useAuth'
import '../styles/page.css'

const { user } = useAuth()

const avatarText = computed(() => (user.value?.userName || '?').slice(0, 1).toUpperCase())
</script>

<template>
  <main class="page">
    <header class="page-header">
      <AppMenuButton />
      <h1>基本信息</h1>
    </header>

    <section class="profile-card">
      <div class="profile-avatar">{{ avatarText }}</div>
      <div class="profile-info">
        <p class="profile-name">{{ user?.userName || '未登录' }}</p>
        <p class="profile-mobile">{{ user?.mobile || '-' }}</p>
      </div>
    </section>

    <section class="page-card">
      <VanCellGroup inset>
        <VanCell title="用户名" :value="user?.userName || '-'" />
        <VanCell title="手机号" :value="user?.mobile || '-'" />
        <VanCell title="用户 ID" :value="user?.id || '-'" />
      </VanCellGroup>
    </section>
  </main>
</template>
