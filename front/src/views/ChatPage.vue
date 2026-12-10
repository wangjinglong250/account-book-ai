<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { Button as VanButton, Field as VanField, Loading as VanLoading, Tag as VanTag } from 'vant'
import { useAuth } from '../composables/useAuth'
import { useChatStream } from '../composables/useChatStream'
import AppMenuButton from '../components/AppMenuButton.vue'
import type { ChatMessage, ConnectionState } from '../types/chat'

const { user } = useAuth()
const draft = ref('')
const sending = ref(false)
const messageList = ref<HTMLElement | null>(null)
const { messages, connectionState, connectionError, connect, reconnect, sendMessage } = useChatStream()

const stateLabels: Record<ConnectionState, string> = {
  unconfigured: '后端未配置',
  idle: '未连接',
  connecting: '连接中',
  connected: '已连接',
  reconnecting: '重连中',
  error: '连接异常',
  closed: '已断开',
}

const stateType = computed(() => {
  if (connectionState.value === 'connected') return 'success'
  if (connectionState.value === 'connecting' || connectionState.value === 'reconnecting') return 'warning'
  if (connectionState.value === 'unconfigured' || connectionState.value === 'error') return 'danger'
  return 'default'
})

const isConnecting = computed(() => ['connecting', 'reconnecting'].includes(connectionState.value))
const canReconnect = computed(() => ['error', 'closed', 'reconnecting'].includes(connectionState.value))

/** 空态示例，点击直接发送 */
const samples = ['午餐 28 元', '打车 15 元', '工资 8000 元']

/** 快捷指令，点击填入输入框 */
const quickActions = [
  { label: '记一笔', text: '帮我记一笔：' },
  { label: '本月支出', text: '查询我本月的支出' },
  { label: '预算提醒', text: '我的预算还剩多少' },
]

async function scrollToBottom() {
  await nextTick()
  if (messageList.value) messageList.value.scrollTop = messageList.value.scrollHeight
}

async function submit(content: string) {
  if (!content || sending.value) return

  sending.value = true
  await sendMessage(content)
  sending.value = false
  await scrollToBottom()
}

async function handleSend() {
  const content = draft.value.trim()
  if (!content) return

  draft.value = ''
  await submit(content)
}

async function handleSample(content: string) {
  await submit(content)
}

function applyQuick(text: string) {
  draft.value = text
}

async function retry(message: ChatMessage) {
  if (sending.value) return
  sending.value = true
  await sendMessage(message.content, message)
  sending.value = false
}

function handleKeydown(event: KeyboardEvent) {
  if (event.key === 'Enter' && !event.shiftKey) {
    event.preventDefault()
    void handleSend()
  }
}

watch(() => messages.value.length, scrollToBottom)
onMounted(connect)
</script>

<template>
  <main class="chat-page">
    <header class="chat-header">
      <div class="chat-header-left">
        <AppMenuButton class="chat-menu-button" />
        <div class="chat-title">
          <h1>AI 记账助手</h1>
          <p>{{ user ? `${user.userName}，` : '' }}描述你的收支，我来帮你整理</p>
        </div>
      </div>
      <div class="connection-status">
        <VanLoading v-if="isConnecting" size="14" color="#ed6a0c" />
        <VanTag :type="stateType" round>{{ stateLabels[connectionState] }}</VanTag>
      </div>
    </header>

    <div v-if="connectionError" class="connection-notice">
      <span>{{ connectionError }}</span>
      <VanButton v-if="canReconnect" size="mini" plain type="primary" @click="reconnect">重新连接</VanButton>
    </div>

    <section ref="messageList" class="message-list" aria-live="polite">
      <div v-if="messages.length === 0" class="welcome-card">
        <div class="welcome-top">
          <span class="welcome-icon">AI</span>
          <div class="welcome-text">
            <h2>今天想记点什么？</h2>
            <p>直接说出金额和用途即可</p>
          </div>
        </div>
        <div class="welcome-samples">
          <button
            v-for="sample in samples"
            :key="sample"
            type="button"
            class="welcome-sample"
            :disabled="sending"
            @click="handleSample(sample)"
          >
            {{ sample }}
          </button>
        </div>
      </div>

      <article
        v-for="message in messages"
        :key="message.id"
        class="message-row"
        :class="`message-row--${message.role}`"
      >
        <div class="message-bubble">
          <p>{{ message.content }}</p>
          <div v-if="message.role === 'user'" class="message-meta">
            <span v-if="message.status === 'sending'">发送中</span>
            <button v-else-if="message.status === 'failed'" type="button" @click="retry(message)">发送失败，点击重试</button>
          </div>
        </div>
      </article>
    </section>

    <div class="quick-actions" aria-label="快捷指令">
      <button
        v-for="action in quickActions"
        :key="action.label"
        type="button"
        class="quick-chip"
        @click="applyQuick(action.text)"
      >
        {{ action.label }}
      </button>
    </div>

    <footer class="composer">
      <VanField
        v-model="draft"
        class="composer-field"
        type="textarea"
        rows="1"
        autosize
        maxlength="500"
        placeholder="例如：午餐花了 28 元"
        :disabled="sending"
        @keydown="handleKeydown"
      />
      <VanButton
        class="send-button"
        type="primary"
        round
        :loading="sending"
        :disabled="!draft.trim()"
        @click="handleSend"
      >
        发送
      </VanButton>
    </footer>
  </main>
</template>

<style scoped>
.chat-page {
  display: flex;
  flex-direction: column;
  width: min(100%, 720px);
  height: 100vh;
  height: 100dvh;
  margin: 0 auto;
  background: #f5f7fa;
  box-shadow: 0 0 30px rgb(31 41 55 / 6%);
}

.chat-header {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: space-between;
  padding: calc(16px + env(safe-area-inset-top)) 18px 14px;
  color: #fff;
  background: linear-gradient(135deg, #1989fa, #4f7cff);
}

.chat-header h1 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}

.chat-header p {
  margin: 5px 0 0;
  color: rgb(255 255 255 / 78%);
  font-size: 12px;
}

.chat-header-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.chat-title {
  min-width: 0;
}

.chat-menu-button {
  color: #fff;
  background: rgb(255 255 255 / 14%);
}

.connection-status {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  gap: 6px;
}

.connection-notice {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 16px;
  color: #ad6800;
  background: #fff7e6;
  font-size: 12px;
}

.message-list {
  flex: 1 1 auto;
  min-height: 0;
  overflow-y: auto;
  padding: 18px 14px;
  scroll-behavior: smooth;
  overscroll-behavior: contain;
}

.welcome-card {
  padding: 16px;
  margin-bottom: 16px;
  border: 1px solid #e5e7eb;
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 4px 14px rgb(31 41 55 / 6%);
}

.welcome-top {
  display: flex;
  align-items: center;
  gap: 12px;
}

.welcome-icon {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  color: #1989fa;
  background: #eaf3ff;
  font-size: 13px;
  font-weight: 600;
}

.welcome-text h2 {
  margin: 0;
  color: #273142;
  font-size: 16px;
  font-weight: 600;
}

.welcome-text p {
  margin: 4px 0 0;
  color: #6b7280;
  font-size: 12px;
}

.welcome-samples {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}

.welcome-sample {
  padding: 6px 12px;
  border: 1px solid #e5e7eb;
  border-radius: 999px;
  color: #273142;
  background: #f5f7fa;
  font-size: 12px;
  cursor: pointer;
}

.welcome-sample:active {
  border-color: #bfdcff;
  background: #eaf3ff;
}

.welcome-sample:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.message-row {
  display: flex;
  margin-bottom: 14px;
}

.message-row--user {
  justify-content: flex-end;
}

.message-row--assistant,
.message-row--system {
  justify-content: flex-start;
}

.message-bubble {
  max-width: 82%;
  padding: 10px 13px;
  border-radius: 16px;
  box-shadow: 0 2px 8px rgb(31 41 55 / 6%);
}

.message-row--user .message-bubble {
  color: #fff;
  background: #1989fa;
  border-bottom-right-radius: 5px;
}

.message-row--assistant .message-bubble,
.message-row--system .message-bubble {
  color: #273142;
  background: #fff;
  border-bottom-left-radius: 5px;
}

.message-bubble p {
  margin: 0;
  line-height: 1.55;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.message-meta {
  margin-top: 5px;
  text-align: right;
  font-size: 11px;
  opacity: 0.8;
}

.message-meta button {
  padding: 0;
  border: 0;
  color: inherit;
  background: transparent;
  text-decoration: underline;
  cursor: pointer;
}

.quick-actions {
  display: flex;
  flex: 0 0 auto;
  gap: 8px;
  overflow-x: auto;
  padding: 8px 12px 0;
  border-top: 1px solid #ebedf0;
  background: #fff;
}

.quick-chip {
  flex: 0 0 auto;
  padding: 6px 12px;
  border: 0;
  border-radius: 999px;
  color: #1989fa;
  background: #eaf3ff;
  font-size: 12px;
  white-space: nowrap;
  cursor: pointer;
}

.quick-chip:active {
  background: #d7e9ff;
}

.composer {
  display: flex;
  flex: 0 0 auto;
  align-items: flex-end;
  gap: 10px;
  padding: 10px 12px calc(10px + env(safe-area-inset-bottom));
  background: #fff;
}

.composer-field {
  flex: 1 1 auto;
  min-width: 0;
  min-height: 44px;
  max-height: 122px;
  overflow-y: auto;
  border-radius: 18px;
  background: #f5f7fa;
}

.send-button {
  flex: 0 0 auto;
  width: 44px;
  height: 44px;
  padding: 0;
  font-size: 13px;
}

@media (min-width: 721px) {
  .chat-page {
    border-right: 1px solid #ebedf0;
    border-left: 1px solid #ebedf0;
  }
}
</style>
