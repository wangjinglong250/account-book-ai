# PostgreSQL 数据源配置与连接验证计划

## Context
项目已有 PostgreSQL JDBC、Flyway 和 pgvector Docker Compose 配置，但 `application.yml` 的默认用户名/密码与 `compose.yaml` 中的数据库凭据不一致，且 PostgreSQL 容器当前未运行。需要统一本地默认配置，并通过容器健康状态、数据库查询和应用启动验证连接及 Flyway/pgvector 初始化。

## 实施步骤
1. 将 `application.yml` 的默认数据库 URL、用户名和密码与 Compose 的 `account_book`、`account_book`、`account_book_dev` 对齐，同时保留 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD` 环境变量覆盖能力。
2. 启动 PostgreSQL Compose 服务，等待健康检查通过。
3. 使用 PostgreSQL 客户端容器执行连接查询，确认数据库可访问并确认 `vector` 扩展已由 Flyway 创建。
4. 使用 Maven Wrapper 构建并启动 Spring Boot 应用，观察 Flyway 和数据源初始化日志，再调用 Actuator health 验证应用侧连接状态。
5. 停止临时启动的服务或保留服务状态，并汇报验证结果；不修改 Redis 或创建业务表。

## 关键文件
- `app/src/main/resources/application.yml`
- `compose.yaml`
- `app/src/main/resources/db/migration/V1__enable_pgvector.sql`

## 验证
- `docker compose up -d postgres`
- `docker compose ps`
- PostgreSQL 查询 `SELECT current_database(), current_user` 和 `pg_extension` 中的 `vector`
- `mvnw.cmd -pl app -am clean verify`
- 启动应用后请求 `http://localhost:8810/actuator/health`
