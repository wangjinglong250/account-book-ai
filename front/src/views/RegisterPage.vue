<script setup lang="ts">
import { reactive, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { Button as VanButton, CellGroup as VanCellGroup, Field as VanField, Form as VanForm, showToast } from 'vant'
import type { FieldRule } from 'vant'
import MathCaptcha from '../components/MathCaptcha.vue'
import { useAuth } from '../composables/useAuth'
import { isApiError } from '../api/http'
import { resolveRedirect } from '../router'
import { captchaRules, mobileRules, passwordRules, userNameRules } from '../utils/authRules'
import '../styles/auth.css'

const route = useRoute()
const router = useRouter()
const { register } = useAuth()

const form = reactive({
  userName: '',
  mobile: '',
  password: '',
  confirmPassword: '',
  captchaId: '',
  captchaAnswer: '',
})
const submitting = ref(false)
const captchaRef = ref<InstanceType<typeof MathCaptcha> | null>(null)

const confirmPasswordRules: FieldRule[] = [
  { required: true, message: '请再次输入密码' },
  { validator: (value: string) => value === form.password, message: '两次输入的密码不一致' },
]

async function handleSubmit() {
  if (submitting.value) return
  if (!form.captchaId) {
    showToast('验证码已失效，请刷新')
    return
  }
  submitting.value = true
  try {
    await register({
      ...form,
      userName: form.userName.trim(),
      mobile: form.mobile.trim(),
      captchaAnswer: form.captchaAnswer.trim(),
    })
    showToast('注册成功')
    await router.replace(resolveRedirect(route.query.redirect))
  } catch (error) {
    showToast(isApiError(error) ? error.message : '注册失败，请稍后重试')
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
      <h1>创建账号</h1>
      <p>注册 AI 记账助手，开始记录每一笔收支</p>
    </header>

    <section class="auth-card">
      <VanForm @submit="handleSubmit">
        <VanCellGroup>
          <VanField
            v-model="form.userName"
            name="userName"
            label="用户名"
            maxlength="32"
            autocomplete="nickname"
            placeholder="2-32 位字母、数字、下划线或中文"
            :rules="userNameRules"
          />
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
            autocomplete="new-password"
            placeholder="8-64 位密码"
            :rules="passwordRules"
          />
          <VanField
            v-model="form.confirmPassword"
            name="confirmPassword"
            label="确认密码"
            type="password"
            maxlength="64"
            autocomplete="new-password"
            placeholder="请再次输入密码"
            :rules="confirmPasswordRules"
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
          <VanButton round block type="primary" native-type="submit" :loading="submitting">注册</VanButton>
        </div>
      </VanForm>
    </section>

    <footer class="auth-footer">
      已有账号？
      <RouterLink :to="{ path: '/login', query: route.query }">去登录</RouterLink>
    </footer>
  </main>
</template>
