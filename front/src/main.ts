import { createApp } from 'vue'
import 'vant/lib/index.css'
import './style.css'
import App from './App.vue'
import { setUnauthorizedHandler } from './api/http'
import { useAuth } from './composables/useAuth'
import router from './router'

// 避免多个请求同时返回 401 时重复跳转
let redirecting = false

/**
 * 全局 401 处理：页面停留期间令牌过期时，清空登录态并跳转登录页。
 * 启动阶段的首次校验由路由守卫负责，这里只处理已处于登录态的失效。
 */
setUnauthorizedHandler(() => {
  const { state, clearAuth } = useAuth()
  const wasLoggedIn = state.user !== null
  clearAuth()

  const current = router.currentRoute.value
  if (!wasLoggedIn || redirecting || current.path === '/login') return

  redirecting = true
  void router
    .replace({ path: '/login', query: { redirect: current.fullPath } })
    .finally(() => {
      redirecting = false
    })
})

createApp(App).use(router).mount('#app')
