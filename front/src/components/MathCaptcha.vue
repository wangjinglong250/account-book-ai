<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { Loading as VanLoading } from 'vant'
import { getCaptcha } from '../api/auth'

// 当前验证码 ID，由父组件随表单一起提交
const captchaId = defineModel<string>('captchaId', { default: '' })

const question = ref('')
const loading = ref(false)
const expired = ref(false)
const failed = ref(false)
let expireTimer: ReturnType<typeof setTimeout> | null = null

function clearTimer() {
  if (expireTimer) {
    clearTimeout(expireTimer)
    expireTimer = null
  }
}

/** 重新获取验证码（验证码一次性，提交失败后也需刷新） */
async function refresh() {
  if (loading.value) return
  clearTimer()
  loading.value = true
  failed.value = false
  try {
    const captcha = await getCaptcha()
    captchaId.value = captcha.captchaId
    question.value = captcha.question
    expired.value = false
    // 到期后标记过期，提示用户点击刷新
    expireTimer = setTimeout(() => {
      expired.value = true
      captchaId.value = ''
    }, Math.max(captcha.expiresInSeconds, 1) * 1000)
  } catch {
    captchaId.value = ''
    question.value = ''
    failed.value = true
  } finally {
    loading.value = false
  }
}

onMounted(refresh)
onBeforeUnmount(clearTimer)

defineExpose({ refresh })
</script>

<template>
  <button
    type="button"
    class="math-captcha"
    :class="{ 'math-captcha--invalid': expired || failed }"
    :disabled="loading"
    title="点击刷新验证码"
    @click="refresh"
  >
    <VanLoading v-if="loading" size="16" color="#628349" />
    <span v-else-if="failed">获取失败，点击重试</span>
    <span v-else-if="expired">已过期，点击刷新</span>
    <span v-else>{{ question }}</span>
  </button>
</template>

<style scoped>
.math-captcha {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 104px;
  height: 32px;
  padding: 0 10px;
  border: 1px solid var(--theme-primary-border);
  border-radius: 8px;
  color: var(--theme-primary);
  background: var(--theme-primary-light);
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 1px;
  white-space: nowrap;
  cursor: pointer;
}

.math-captcha--invalid {
  border-color: #ffd6d6;
  color: #ee0a24;
  background: #fff5f5;
  font-size: 12px;
  font-weight: 400;
  letter-spacing: 0;
}

.math-captcha:disabled {
  cursor: wait;
}
</style>
