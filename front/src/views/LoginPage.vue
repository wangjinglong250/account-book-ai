<script setup lang="ts">
import { reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { Button as VanButton, CellGroup as VanCellGroup, Field as VanField, Form as VanForm, showToast } from 'vant'
import MathCaptcha from '../components/MathCaptcha.vue'
import { useAuth } from '../composables/useAuth'
import { isApiError } from '../api/http'
import { resolveRedirect } from '../router'
import { captchaRules, mobileRules, passwordRules } from '../utils/authRules'
import '../styles/auth.css'

const route = useRoute()
const router = useRouter()
const { login } = useAuth()

const form = reactive({
  mobile: '',
  password: '',
  captchaId: '',
  captchaAnswer: '',
})
const submitting = ref(false)
const captchaRef = ref<InstanceType<typeof MathCaptcha> | null>(null)

async function handleSubmit() {
  if (submitting.value) return
  if (!form.captchaId) {
    showToast('验证码已失效，请刷新')
    return
  }
  submitting.value = true
  try {
    await login({ ...form, mobile: form.mobile.trim(), captchaAnswer: form.captchaAnswer.trim() })
    showToast('登录成功')
    await router.replace(resolveRedirect(route.query.redirect))
  } catch (error) {
    showToast(isApiError(error) ? error.message : '登录失败，请稍后重试')
    // 验证码一次性，失败后刷新并清空答案
    form.captchaAnswer = ''
    void captchaRef.value?.refresh()
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <main class="auth-page">
    <header class="auth-header">
      <h1>欢迎回来</h1>
      <p>登录 AI 记账助手，继续记录你的收支</p>
    </header>

    <section class="auth-card">
      <VanForm @submit="handleSubmit">
        <VanCellGroup>
          <VanField
            v-model="form.mobile"
            name="mobile"
            label="手机号"
            type="tel"
            maxlength="11"
            autocomplete="username"
            placeholder="请输入手机号"
            :rules="mobileRules"
          />
          <VanField
            v-model="form.password"
            name="password"
            label="密码"
            type="password"
            maxlength="64"
            autocomplete="current-password"
            placeholder="请输入密码"
            :rules="passwordRules"
          />
          <VanField
            v-model="form.captchaAnswer"
            name="captchaAnswer"
            label="验证码"
            type="text"
            inputmode="numeric"
            maxlength="6"
            autocomplete="off"
            placeholder="请输入计算结果"
            :rules="captchaRules"
          >
            <template #button>
              <MathCaptcha ref="captchaRef" v-model:captcha-id="form.captchaId" />
            </template>
          </VanField>
        </VanCellGroup>

        <div class="auth-actions">
          <VanButton round block type="primary" native-type="submit" :loading="submitting">登录</VanButton>
        </div>
      </VanForm>
    </section>

    <footer class="auth-footer">
      还没有账号？
      <RouterLink :to="{ path: '/register', query: route.query }">立即注册</RouterLink>
    </footer>
  </main>
</template>
