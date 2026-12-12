<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Icon as VanIcon, Loading as VanLoading, Popup as VanPopup, showToast } from 'vant'
import { useAuth } from '../composables/useAuth'
import { useDrawer } from '../composables/useDrawer'
import { useMenus } from '../composables/useMenus'

const route = useRoute()
const router = useRouter()
const { visible, close } = useDrawer()
const { user, logout } = useAuth()
const { menus, loaded, loadMenus, resetMenus } = useMenus()

const loading = ref(false)

/** 已折叠的一级菜单 ID，默认全部展开 */
const collapsed = ref<Set<string>>(new Set())

function toggleGroup(id: string) {
  const next = new Set(collapsed.value)
  if (next.has(id)) {
    next.delete(id)
  } else {
    next.add(id)
  }
  collapsed.value = next
}

/** 抽屉打开时按需加载菜单 */
async function ensureMenus() {
  if (loaded.value || loading.value) return
  loading.value = true
  try {
    await loadMenus()
  } catch {
    showToast('菜单加载失败，请稍后重试')
  } finally {
    loading.value = false
  }
}

watch(visible, (shown) => {
  if (shown) void ensureMenus()
})

const avatarText = computed(() => (user.value?.userName || '?').slice(0, 1).toUpperCase())

const maskedMobile = computed(() => {
  const mobile = user.value?.mobile
  if (!mobile || mobile.length < 7) return ''
  return `${mobile.slice(0, 3)}****${mobile.slice(-4)}`
})

function isActive(path: string) {
  return route.path === path
}

async function go(path: string) {
  close()
  if (route.path !== path) {
    await router.push(path)
  }
}

async function handleLogout() {
  close()
  resetMenus()
  await logout()
  await router.replace('/login')
}
</script>

<template>
  <VanPopup
    v-model:show="visible"
    position="left"
    round
    class="app-drawer"
    :style="{ width: '76%', maxWidth: '288px', height: '100%' }"
  >
    <div class="drawer">
      <header class="drawer-header">
        <div class="drawer-avatar">{{ avatarText }}</div>
        <div class="drawer-user">
          <p class="drawer-name">{{ user?.userName || '未登录' }}</p>
          <p class="drawer-mobile">{{ maskedMobile || '欢迎使用 AI 记账助手' }}</p>
        </div>
      </header>

      <nav class="drawer-nav" aria-label="主菜单">
        <div v-if="loading" class="drawer-loading">
          <VanLoading size="18" color="#628349" />
          <span>菜单加载中</span>
        </div>

        <div v-for="menu in menus" :key="menu.id" class="drawer-group">
          <button
            v-if="menu.children.length > 0"
            type="button"
            class="drawer-item drawer-item--group"
            :aria-expanded="!collapsed.has(menu.id)"
            @click="toggleGroup(menu.id)"
          >
            <VanIcon :name="menu.icon || 'apps-o'" size="18" />
            <span class="drawer-item-label">{{ menu.name }}</span>
            <VanIcon
              name="arrow-down"
              size="12"
              class="drawer-chevron"
              :class="{ 'drawer-chevron--collapsed': collapsed.has(menu.id) }"
            />
          </button>

          <button
            v-else
            type="button"
            class="drawer-item"
            :class="{ 'drawer-item--active': isActive(menu.path) }"
            @click="go(menu.path)"
          >
            <VanIcon :name="menu.icon || 'apps-o'" size="18" />
            <span>{{ menu.name }}</span>
          </button>

          <div v-if="menu.children.length > 0 && !collapsed.has(menu.id)" class="drawer-children">
            <button
              v-for="child in menu.children"
              :key="child.id"
              type="button"
              class="drawer-item drawer-item--child"
              :class="{ 'drawer-item--active': isActive(child.path) }"
              @click="go(child.path)"
            >
              <VanIcon :name="child.icon || 'apps-o'" size="16" />
              <span>{{ child.name }}</span>
            </button>
          </div>
        </div>

        <p v-if="!loading && menus.length === 0" class="drawer-empty">暂无可用菜单</p>
      </nav>

      <footer class="drawer-footer">
        <button type="button" class="drawer-logout" @click="handleLogout">退出登录</button>
      </footer>
    </div>
  </VanPopup>
</template>

<style scoped>
.drawer {
  display: flex;
  flex-direction: column;
  height: 100%;
  background: var(--theme-card);
}

.drawer-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: calc(24px + env(safe-area-inset-top)) 18px 18px;
  color: var(--theme-text);
  background: linear-gradient(135deg, var(--theme-header-from), var(--theme-header-to));
}

.drawer-avatar {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  border-radius: 50%;
  color: var(--theme-primary);
  background: var(--theme-card);
  font-size: 20px;
  font-weight: 600;
}

.drawer-user {
  min-width: 0;
}

.drawer-name {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
}

.drawer-mobile {
  margin: 4px 0 0;
  color: var(--theme-text-2);
  font-size: 12px;
}

.drawer-nav {
  flex: 1 1 auto;
  min-height: 0;
  overflow-y: auto;
  padding: 12px;
}

.drawer-item {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding: 13px 14px;
  border: 0;
  border-radius: 10px;
  color: var(--theme-text);
  background: transparent;
  font-size: 15px;
  text-align: left;
  cursor: pointer;
}

.drawer-item + .drawer-item {
  margin-top: 4px;
}

.drawer-group + .drawer-group {
  margin-top: 4px;
}

.drawer-item-label {
  flex: 1 1 auto;
  min-width: 0;
}

.drawer-chevron {
  margin-left: auto;
  color: var(--theme-text-3);
  transition: transform 0.18s ease;
}

.drawer-chevron--collapsed {
  transform: rotate(-90deg);
}

.drawer-children {
  padding-left: 14px;
}

.drawer-item--child {
  padding: 10px 14px 10px 20px;
  color: var(--theme-text-2);
  font-size: 14px;
}

.drawer-item--child.drawer-item--active {
  color: var(--theme-primary);
}

.drawer-item--active {
  color: var(--theme-primary);
  background: var(--theme-primary-light);
  font-weight: 600;
}

.drawer-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 18px 0;
  color: var(--theme-text-2);
  font-size: 13px;
}

.drawer-empty {
  padding: 18px 0;
  color: var(--theme-text-3);
  font-size: 13px;
  text-align: center;
}

.drawer-footer {
  flex: 0 0 auto;
  padding: 12px 16px calc(16px + env(safe-area-inset-bottom));
  border-top: 1px solid var(--theme-border);
}

.drawer-logout {
  width: 100%;
  padding: 11px 0;
  border: 1px solid var(--theme-border);
  border-radius: 10px;
  color: #ee0a24;
  background: var(--theme-card);
  font-size: 14px;
  cursor: pointer;
}
</style>
