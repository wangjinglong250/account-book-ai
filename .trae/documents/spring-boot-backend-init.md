# 后端 app 模块初始化计划

## Context

仓库当前前端位于 `front/`，没有 Java/Maven 后端。此次需要在仓库根目录创建独立 `app/` 后端目录，Java 根包名为 `account.ai`，并保留前端独立构建。用户指定 Spring Boot 4.1.0、Java 25、Spring AI 2.0、PostgreSQL/pgvector 14+、Redis Redisson、Maven 与 Springdoc 依赖 3.0.2；已确认兼容优先，采用根级 Maven 聚合工程，并需要 Maven Wrapper、Docker Compose、本地数据库迁移。

## 推荐实现

1. 根目录增加 Maven 聚合 `pom.xml`（`packaging=pom`，聚合 `app`），统一管理 Java 与依赖版本；新增 Maven Wrapper，固定 Maven 发行版。`app/` 保持独立 Maven 子模块，前端 `front/` 不纳入 Maven 构建。
2. 新增 `app/pom.xml` 和最小 Spring Boot 启动应用，源码包路径为 `app/src/main/java/account/ai/`。按需加入 Web、PostgreSQL、Spring AI、Redisson、Springdoc、Flyway 等依赖，不预建无用空业务层。
3. 新增 `app/src/main/resources/application.yml`，通过环境变量配置数据库、Redis 与 AI 凭据，不提交真实密钥；增加本地开发所需的健康检查与 OpenAPI/Swagger UI 配置。
4. 采用 Flyway，新增首个迁移脚本；仅建立基础 schema/启用 pgvector 扩展，不预设未定义的记账业务表和向量维度。
5. 根目录新增 `compose.yaml`，提供本地 PostgreSQL（带 pgvector 扩展）与 Redis 服务、持久化卷及健康检查；凭据限定为开发用途。
6. 更新根 `.gitignore`，忽略 Maven `target/`，保留现有前端与环境文件规则。

## 版本策略

用户选择兼容优先。实施时先核验 Maven 仓库中指定版本是否可解析，并检查 Spring Boot BOM、Spring AI BOM、Java 25 基线及 Springdoc 依赖的兼容范围。`Springdoc 3.0.2` 按用户澄清解释为依赖版本，而非 OpenAPI 规范版本。只有能解析且兼容时才采用指定版本；否则选择有依据的兼容版本，并在交付时清楚列出差异与原因，不凭猜测锁定版本。PostgreSQL/pgvector 镜像版本也需确认实际包含扩展。

## 关键文件

- `pom.xml`：根聚合工程与共享版本/插件管理
- `.mvn/wrapper/`、`mvnw`、`mvnw.cmd`：Maven Wrapper
- `app/pom.xml`：后端模块依赖
- `app/src/main/java/account/ai/`：应用启动类
- `app/src/main/resources/application.yml`：外部化配置
- `app/src/main/resources/db/migration/`：Flyway 迁移
- `compose.yaml`：PostgreSQL/pgvector 与 Redis 本地服务
- `.gitignore`：Maven 构建产物忽略规则

## 验证

- 核验 Wrapper Maven 版本、Java 25 运行环境及关键 Maven 依赖解析；检查最终依赖树中的 Boot、Spring AI、Springdoc、PostgreSQL 与 Redisson 版本。
- 运行 `mvnw.cmd -pl app -am clean verify`。
- 运行 `docker compose config`；启动本地服务后确认 PostgreSQL 可连接、`vector` 扩展存在且 Redis 可用。
- 启动 Spring Boot 应用，确认 Flyway 成功执行、健康检查可访问、OpenAPI/Swagger UI 端点正常。
