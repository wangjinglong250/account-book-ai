# 全局安装 Maven 3.9.12 计划

## Context
用户希望在 Windows 上安装全局 Apache Maven 3.9.12，以便在项目目录外也能使用 `mvn` 命令。项目当前已包含 Maven Wrapper；全局安装仅提供系统级命令入口，不替代 Wrapper。

## 实施步骤
1. 检查当前 Maven 是否已安装，以及 `JAVA_HOME`、`PATH` 和 Java 版本，避免覆盖已有配置。
2. 选择适合当前 Windows 环境的安装方式，将官方 Maven 3.9.12 二进制发行包安装至可维护的位置。
3. 配置 `MAVEN_HOME`（或 `M2_HOME`）及 PATH，使新开的 PowerShell 能调用 `mvn`。
4. 验证 `mvn -version` 显示 Maven 3.9.12，并确认其使用 Java 25。

## 验证
在新的 PowerShell 会话中执行 `mvn -version`；如当前会话未刷新 PATH，另行解释刷新方式。