# 用户注册与登录实施计划

## Context

当前项目后端已有 Spring Boot 4.1、Java 25、MyBatis-Plus 和 PostgreSQL/Flyway 基础，但没有用户模型或认证接口；前端是 Vue 3 + Vant 聊天页，尚无路由和登录态。需要实现用户注册、手机号登录及验证码，并保护聊天访问。计划采用服务端 Session Cookie，兼容现有原生 `fetch` 和 `EventSource`；验证码首期采用服务端算术题。

## 推荐实现

1. **数据库与用户持久化**
   - 在 `app/src/main/resources/db/migration` 增加版本迁移，创建 `ams_user`：`id BIGINT` 雪花业务主键、`user_name` 与 `mobile` 唯一且非空、密码哈希列；包含必要的用户创建时间。唯一性由数据库约束保证。
   - 保持既有 `V1__enable_pgvector.sql` 不变。先验证现有 `flyway-core` 与 PostgreSQL 模块能否在 Boot 4 自动运行迁移；若不能，在 `app/pom.xml` 补充兼容的 Flyway 自动配置依赖。
   - 使用现有 MyBatis-Plus Boot 4 starter 与 `@MapperScan("account.ai.dao")`，在 `model/dao/service` 分层实现用户实体、Mapper 和业务服务。使用 MyBatis-Plus `ASSIGN_ID` 雪花 ID，密码仅存 BCrypt 哈希；确认密码仅用于注册校验，不持久化。

2. **Spring Security 与认证接口**
   - 在 `app/pom.xml` 引入 Spring Boot 4 管理的 Spring Security starter，配置 `SecurityFilterChain`。验证码、注册、登录接口匿名访问；聊天接口仅允许认证会话访问；健康检查和 API 文档按现有开发用途配置访问规则。
   - 提供验证码、注册、登录、当前用户、退出接口。登录标识为手机号；注册成功后建立会话。统一返回稳定错误码，认证失败不泄露手机号是否存在。启用 CSRF 防护并向前端提供 CSRF token 获取方式，不全局关闭 CSRF。
   - 验证码由服务端生成并保存 challenge、答案与有效期；校验后作废，禁止重放。复用 Redis/Redisson 存储前先确认当前配置绑定有效；如依赖 Redis，明确本地运行条件。不要将答案写入日志。

3. **前端登录注册与聊天保护**
   - 在 `front` 增加 Vue Router、登录/注册页和认证状态/API 模块。表单字段按需求实现，前端与后端共同校验必填项、密码确认及手机号格式；验证码失败或过期后允许刷新。
   - 将 `front/src/App.vue` 从固定渲染聊天页改为路由出口，登录后返回原访问目标，增加退出入口；`ChatPage` 设为需登录页面。
   - 在 `front/src/composables/useChatStream.ts` 的 fetch 与 EventSource 请求中携带 Cookie 凭证，并处理未认证状态，停止无效重连并引导重新登录。优先采用同源部署/开发代理；若实际跨域，再按部署域名配置 CORS、Cookie SameSite 和 HTTPS。

## 关键文件

- `app/pom.xml`
- `app/src/main/resources/application.yml`
- `app/src/main/resources/db/migration/V1__enable_pgvector.sql`（仅核对，不修改）及新增用户迁移
- `app/src/main/java/account/ai/AccountAiApplication.java`（复用现有 Mapper 扫描）
- `front/src/App.vue`
- `front/src/composables/useChatStream.ts`
- `front/package.json`（增加路由依赖）

## 验证

- 后端运行 Maven 测试及 `./mvnw.cmd -pl app -am verify`；覆盖迁移、雪花 ID、重复用户名/手机号、密码哈希、注册校验、验证码过期/错误/重放、登录失败与成功、会话、CSRF、退出及未认证访问。
- 使用 PostgreSQL 集成验证新迁移、唯一约束和 Mapper 行为；检查 Flyway 实际执行记录。
- 前端执行 `pnpm typecheck` 与 `pnpm build`；验证注册/登录表单、验证码刷新、路由保护、登录回跳、退出和聊天 SSE Cookie 凭证。
- 最终启动前后端做端到端验证；数据库或 Redis 不可用时明确记录环境阻塞，不将未运行的验证报告为通过。

## 首期默认约定

手机号作为登录名；注册成功自动登录；登录和注册均使用算术验证码；固定会话时长、不提供“记住我”；暂不实现找回密码、短信验证或用户禁用功能。密码规则采用最少 8 位并限制合理最大长度，用户名和手机号采用服务端格式校验；如需其他规则或跨域生产部署，应在实施前补充确认。
