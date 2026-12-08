# MyBatis-Plus 与分层包计划

## Context
后端目前已配置 Spring Boot 4.1.0、PostgreSQL JDBC 和 Flyway，但尚无 ORM 集成或业务分层包。此次加入与 Spring Boot 4 对应的 MyBatis-Plus starter，并建立用户指定的包结构；不创建业务实体、表或接口。

## 实施
1. 在根 `pom.xml` 增加 MyBatis-Plus 版本属性 `3.5.19`，在 `app/pom.xml` 加入 `com.baomidou:mybatis-plus-spring-boot4-starter`。
2. 在 `AccountAiApplication` 添加 `@MapperScan("account.ai.dao")`，集中启用 DAO Mapper 扫描。
3. 新建 `account.ai.controller`、`account.ai.service`、`account.ai.dao`、`account.ai.model` 包，以最小的 `package-info.java` 占位，便于版本控制跟踪空包。
4. 保留现有 PostgreSQL datasource、JDBC 与 Flyway 配置，不增加业务表或迁移。

## 验证
运行 `mvn -pl app -am clean verify`，确认依赖解析、编译和测试通过。