<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { Button as VanButton, Field as VanField, Icon as VanIcon, Loading as VanLoading, Tag as VanTag } from 'vant'
import { getOrCreateChatSession } from '../api/chat'
import { useAuth } from '../composables/useAuth'
import { useChatStream } from '../composables/useChatStream'
import AppMenuButton from '../components/AppMenuButton.vue'
import type { ChatMessage, ConnectionState } from '../types/chat'

const { user } = useAuth()
const draft = ref('')
const sending = ref(false)
const historyLoading = ref(false)
const historyError = ref('')
const messageList = ref<HTMLElement | null>(null)
const { messages, connectionState, connectionError, connect, reconnect, setHistory, sendMessage, appendLocalMessage } = useChatStream()
/** 是否加载到过真实历史消息（用于区分空态卡片与本地欢迎语） */
const hasRealHistory = ref(false)

/** 距离底部小于该阈值视为「贴底」，新消息会自动跟随滚动 */
const BOTTOM_THRESHOLD = 80
/** 用户是否停留在底部附近 */
const stickyToBottom = ref(true)
/** 离开底部期间累积的新消息数，用于角标提示 */
const unreadCount = ref(0)
const showBackToBottom = computed(() => !stickyToBottom.value)

function isAtBottom() {
  const el = messageList.value
  if (!el) return true
  return el.scrollHeight - el.scrollTop - el.clientHeight < BOTTOM_THRESHOLD
}

function handleScroll() {
  const atBottom = isAtBottom()
  stickyToBottom.value = atBottom
  if (atBottom) unreadCount.value = 0
}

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
/** 仅在建立连接、流式接收或异常时展示状态，空闲时不占位 */
const showConnectionTag = computed(() => ['connecting', 'reconnecting', 'connected', 'error'].includes(connectionState.value))
const canReconnect = computed(() => ['error', 'closed', 'reconnecting'].includes(connectionState.value))

/** 空态示例，点击直接发送 */
const samples = ['午餐 28 元', '打车 15 元', '工资 8000 元']

/** 快捷指令，点击填入输入框 */
const quickActions = [
  { label: '记一笔', text: '帮我记一笔：' },
  { label: '本月支出', text: '查询我本月的支出' },
  { label: '预算提醒', text: '我的预算还剩多少' },
]

/** 距上次进入聊天页超过该间隔（2 小时），再次进入时触发欢迎语 */
const WELCOME_THRESHOLD_MS = 2 * 60 * 60 * 1000
/** 记录上次进入聊天页的活跃时间（localStorage，纯前端判定，不存库） */
const LAST_ACTIVE_KEY = 'ams_chat_last_active_at'

/** 随机选一句欢迎语，带用户名；未取到用户名时兜底为「你」 */
function buildGreeting(userName?: string): string {
  const who = userName && userName.trim() ? userName : '你'
  const templates = [
    `${who}，好久不见～今天有什么收支要记录吗？`,
    `${who}，欢迎回来！告诉我你的花销，我来帮你理清楚`,
    `嘿${who}，想看看最近的账单，还是记一笔新的？`,
    `${who}，我在呢～直接说金额和用途就行`,
  ]
  return templates[Math.floor(Math.random() * templates.length)] ?? `${who}，欢迎回来！`
}

/**
 * 进入聊天页后判定是否需要欢迎语：
 * - 首次进入（无记录）→ 欢迎
 * - 距上次活跃超过阈值 → 欢迎
 * - 站内短时间切换回来（间隔 < 阈值）→ 不欢迎
 * 判定后立即刷新活跃时间，保证下次判定准确。
 */
function maybeGreet() {
  const now = Date.now()
  const lastActive = Number(localStorage.getItem(LAST_ACTIVE_KEY))
  const shouldGreet = Number.isNaN(lastActive) || now - lastActive > WELCOME_THRESHOLD_MS
  localStorage.setItem(LAST_ACTIVE_KEY, String(now))
  if (!shouldGreet) return
  appendLocalMessage({
    id: `welcome-${now}`,
    role: 'assistant',
    content: buildGreeting(user.value?.userName),
    createdAt: new Date().toISOString(),
    status: 'sent',
  })
}

async function scrollToBottom() {
  await nextTick()
  if (messageList.value) messageList.value.scrollTop = messageList.value.scrollHeight
  stickyToBottom.value = true
  unreadCount.value = 0
}

async function submit(content: string) {
  if (!content || sending.value || historyLoading.value) return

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

async function loadSessionHistory() {
  historyLoading.value = true
  historyError.value = ''
  try {
    const history = await getOrCreateChatSession()
    setHistory(history.messages.map((message) => ({
      id: message.id,
      role: message.role,
      content: message.content,
      createdAt: message.createdAt,
      status: 'sent',
    })))
    hasRealHistory.value = history.messages.length > 0
    await scrollToBottom()
  } catch (error) {
    historyError.value = error instanceof Error ? error.message : '会话和历史消息加载失败'
  } finally {
    historyLoading.value = false
  }
}

watch(() => messages.value.length, (newLen, oldLen) => {
  // 仅当用户贴底时才自动跟随滚动；向上翻看历史时不抢焦点，只累加未读
  if (stickyToBottom.value) {
    void scrollToBottom()
  } else if (newLen > oldLen) {
    unreadCount.value += newLen - oldLen
  }
})
onMounted(async () => {
  await loadSessionHistory()
  // 欢迎语不依赖历史加载是否成功：后端异常时也先问候，避免页面空白
  maybeGreet()
  connect()
})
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
      <div v-if="showConnectionTag" class="connection-status">
        <VanLoading v-if="isConnecting" size="14" color="#ed6a0c" />
        <VanTag :type="stateType" round>{{ stateLabels[connectionState] }}</VanTag>
      </div>
    </header>

    <div v-if="connectionError" class="connection-notice">
      <span>{{ connectionError }}</span>
      <VanButton v-if="canReconnect" size="mini" plain type="primary" @click="reconnect">重新连接</VanButton>
    </div>

    <div v-if="historyError" class="connection-notice">
      <span>{{ historyError }}</span>
      <VanButton size="mini" plain type="primary" @click="loadSessionHistory">重试</VanButton>
    </div>

    <div class="message-list-wrapper">
    <section ref="messageList" class="message-list" aria-live="polite" @scroll="handleScroll">
      <div v-if="historyLoading" class="welcome-card">
        <VanLoading size="24">正在加载会话和历史消息...</VanLoading>
      </div>
      <div v-else-if="!hasRealHistory" class="welcome-card">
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
            :disabled="sending || historyLoading"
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
    <button
      v-show="showBackToBottom"
      type="button"
      class="back-to-bottom"
      :aria-label="unreadCount > 0 ? `回到底部，有 ${unreadCount} 条新消息` : '回到底部'"
      @click="scrollToBottom"
    >
      <VanIcon name="arrow-down" />
      <span v-if="unreadCount > 0" class="back-to-bottom__badge">{{ unreadCount > 99 ? '99+' : unreadCount }}</span>
    </button>
    </div>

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
        :disabled="sending || historyLoading"
        @keydown="handleKeydown"
      />
      <VanButton
        class="send-button"
        type="primary"
        round
        :loading="sending"
        :disabled="!draft.trim() || historyLoading"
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
  background: var(--theme-bg);
  box-shadow: 0 0 30px rgb(80 60 40 / 6%);
}

.chat-header {
  display: flex;
  flex: 0 0 auto;
  align-items: center;
  justify-content: space-between;
  padding: calc(16px + env(safe-area-inset-top)) 18px 14px;
  color: var(--theme-text);
  background: linear-gradient(135deg, var(--theme-header-from), var(--theme-header-to));
}

.chat-header h1 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}

.chat-header p {
  margin: 5px 0 0;
  color: var(--theme-text-2);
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
  color: var(--theme-text);
  background: rgb(61 46 31 / 10%);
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

.message-list-wrapper {
  position: relative;
  flex: 1 1 auto;
  min-height: 0;
}

.message-list {
  height: 100%;
  overflow-y: auto;
  padding: 18px 14px;
  scroll-behavior: smooth;
  overscroll-behavior: contain;
}

.welcome-card {
  padding: 16px;
  margin-bottom: 16px;
  border: 1px solid var(--theme-border);
  border-radius: 16px;
  background: var(--theme-card);
  box-shadow: 0 4px 14px rgb(80 60 40 / 8%);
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
  color: var(--theme-primary);
  background: var(--theme-primary-light);
  font-size: 13px;
  font-weight: 600;
}

.welcome-text h2 {
  margin: 0;
  color: var(--theme-text);
  font-size: 16px;
  font-weight: 600;
}

.welcome-text p {
  margin: 4px 0 0;
  color: var(--theme-text-2);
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
  border: 1px solid var(--theme-border);
  border-radius: 999px;
  color: var(--theme-text);
  background: var(--theme-surface);
  font-size: 12px;
  cursor: pointer;
}

.welcome-sample:active {
  border-color: var(--theme-primary-border);
  background: var(--theme-primary-light);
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
  box-shadow: 0 2px 8px rgb(80 60 40 / 8%);
}

.message-row--user .message-bubble {
  color: var(--theme-text);
  background: var(--theme-bubble-user);
  border-bottom-right-radius: 5px;
}

.message-row--assistant .message-bubble,
.message-row--system .message-bubble {
  color: #fff;
  background: var(--theme-primary);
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
  color: var(--theme-text-2);
  font-size: 11px;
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
  border-top: 1px solid var(--theme-border);
  background: var(--theme-card);
}

.quick-chip {
  flex: 0 0 auto;
  padding: 6px 12px;
  border: 0;
  border-radius: 999px;
  color: var(--theme-primary);
  background: var(--theme-primary-light);
  font-size: 12px;
  white-space: nowrap;
  cursor: pointer;
}

.quick-chip:active {
  background: #d3e2c2;
}

.composer {
  display: flex;
  flex: 0 0 auto;
  align-items: flex-end;
  gap: 10px;
  padding: 10px 12px calc(10px + env(safe-area-inset-bottom));
  background: var(--theme-card);
}

.composer-field {
  flex: 1 1 auto;
  min-width: 0;
  min-height: 44px;
  max-height: 122px;
  overflow-y: auto;
  border-radius: 18px;
  background: var(--theme-surface);
}

.send-button {
  flex: 0 0 auto;
  width: 44px;
  height: 44px;
  padding: 0;
  font-size: 13px;
}

.back-to-bottom {
  position: absolute;
  right: 16px;
  bottom: 16px;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  padding: 0;
  border: 0;
  border-radius: 50%;
  color: var(--theme-primary);
  background: var(--theme-card);
  box-shadow: 0 4px 14px rgb(80 60 40 / 18%);
  cursor: pointer;
  z-index: 2;
  transition: transform 0.15s ease;
}

.back-to-bottom:active {
  transform: scale(0.92);
}

.back-to-bottom__badge {
  position: absolute;
  top: -4px;
  right: -4px;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 9px;
  color: #fff;
  background: #ee0a24;
  font-size: 11px;
  line-height: 18px;
  text-align: center;
  box-sizing: border-box;
}

@media (min-width: 721px) {
  .chat-page {
    border-right: 1px solid var(--theme-border);
    border-left: 1px solid var(--theme-border);
  }
}
</style>
