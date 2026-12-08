# Vue 3 + Vant + SSE 对话首页实施计划

## Context

当前仓库只有 Git 元数据，尚无业务代码。目标是在仓库根目录初始化一个基于 Vue 3、TypeScript、Vite 和 Vant 的移动端前端应用，访问 `/` 即显示聊天页面。聊天采用“POST 发送用户消息 + 原生 EventSource 接收 SSE 回复”的方式；后端尚未完成，因此接口地址先通过 Vite 环境变量提供明确占位，并在未配置时展示可理解的页面状态。

## 实施步骤

1. **初始化工程与依赖**
   - 在仓库根目录建立 Vue 3 + TypeScript + Vite 项目。
   - 使用 pnpm 管理依赖，安装 `vue`、`vant`、`vite`、`@vitejs/plugin-vue`、`typescript`、`vue-tsc`。
   - 配置 `dev`、`build`、`typecheck`、`preview` 脚本，生成并保留 `pnpm-lock.yaml`。
   - 配置 `.gitignore`，排除 `node_modules`、`dist` 和本地环境变量。

2. **建立应用入口与移动端基础样式**
   - 在 `index.html` 配置移动端 viewport 和页面标题。
   - 在 `src/main.ts` 挂载应用，并引入 Vant 与全局样式。
   - `src/App.vue` 直接渲染聊天页，不引入 Vue Router 或 Pinia。
   - 在 `src/style.css` 设置全屏布局、`100dvh`、安全区、背景与基础字体。

3. **定义接口占位配置与数据类型**
   - 新增 `.env.example`，提供 `VITE_CHAT_API_BASE_URL`、`VITE_CHAT_SSE_PATH`、`VITE_CHAT_SEND_PATH` 等占位项。
   - 在 `src/config/chat.ts` 集中读取配置、拼装 URL 并识别后端未配置状态，避免业务代码硬编码地址。
   - 在 `src/types/chat.ts` 定义聊天消息、发送状态、SSE 载荷和连接状态类型。

4. **实现 SSE 与发送逻辑**
   - 在 `src/composables/useChatStream.ts` 管理唯一 `EventSource` 实例。
   - 实现连接、自动重连状态展示、手动重连、组件卸载关闭连接，以及 JSON/纯文本消息解析与消息 ID 去重。
   - 使用原生 `fetch POST` 将 `content` 和 `clientMessageId` 发送到占位接口；助手回复仅从 SSE 接收，避免重复。
   - 后端 URL 未配置时不发起无效请求，并返回明确的“后端未配置”状态。

5. **实现聊天首页**
   - 在 `src/views/ChatPage.vue` 构建顶部连接状态、中部消息列表、底部输入区的单屏移动端布局。
   - 使用 Vant 的输入框、按钮、状态标签、加载和空状态组件。
   - 支持用户消息即时展示、发送中/失败状态、失败重试、空文本校验、Enter 发送、Shift+Enter 换行、新消息自动滚动到底部。
   - 页面卸载时释放 SSE 连接，避免热更新或后续页面切换产生重复连接。

## 关键文件

- `package.json`：依赖与项目命令。
- `vite.config.ts`：Vite 与 Vue 插件配置。
- `.env.example`：后端接口占位配置。
- `src/config/chat.ts`：接口 URL 与配置状态。
- `src/types/chat.ts`：聊天和 SSE 类型。
- `src/composables/useChatStream.ts`：SSE 生命周期与 POST 发送逻辑。
- `src/views/ChatPage.vue`：首页聊天界面与交互。
- `src/App.vue`、`src/main.ts`、`src/style.css`：应用入口和全局布局。

## 验证

1. 执行 `pnpm install`、`pnpm typecheck`、`pnpm build`，确认依赖、类型检查和生产构建全部通过。
2. 启动 `pnpm dev`，访问 `/`，确认聊天首页正常显示；未配置后端时明确提示且不产生持续无效请求。
3. 检查空消息不可发送、输入与本地消息展示正常、移动端布局和安全区适配正确。
4. 使用浏览器验证 375×667、390×844、412×915 三种视口。
5. 若可临时提供 SSE/POST 服务，再验证单一 SSE 长连接、消息接收、发送失败状态、自动/手动重连及卸载清理；当前阶段不创建额外模拟后端文件。