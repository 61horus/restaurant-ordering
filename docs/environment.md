# 开发环境与验证方法

> 记录日期 2026-12-13。本文写"怎么把环境跑起来、怎么确认它是对的"。
> **本文不含任何密码**；连接配置的真实密码只在本地 `db.properties`（已被 `.gitignore` 忽略）。

---

## 1. 版本

| 组件 | 版本 | 说明 |
|---|---|---|
| 操作系统 | Windows 11 (amd64) | |
| JDK | Temurin 1.8.0_504 | 编译与运行都用它；机器上另一个 JDK 25 仅供其他工具，本项目不用 |
| Maven | 3.9.16 | 已验证 `mvn -v` 报 Java 1.8 |
| MySQL Server | 8.0.39 | 服务自动启动，端口 3306 |
| 数据库客户端 | MySQL Workbench 8.0 CE | |
| Tomcat | 9.0.125 | 必须是 9.x，见第 4 节 |
| Spring | 5.3.39 | |
| MyBatis | 3.5.13 | |
| MySQL Connector/J | 8.0.33 | |

---

## 2. 数据库

### 2.1 库与账号

- 库名：`restaurant_db`，字符集 `utf8mb4` / `utf8mb4_0900_ai_ci`
- 应用账号：`restaurant_app`@`localhost`，权限 **仅** `SELECT, INSERT, UPDATE, DELETE`

```sql
CREATE USER 'restaurant_app'@'localhost' IDENTIFIED BY '<本地密码>';
GRANT SELECT, INSERT, UPDATE, DELETE ON restaurant_db.* TO 'restaurant_app'@'localhost';
```

不给 `CREATE` / `ALTER` / `DROP`：建表改表由管理员执行脚本，应用只做数据读写。这样应用出问题不会破坏表结构。

该账号的实际认证插件是 `mysql_native_password`（本机 `my.ini` 的 `authentication_policy` 优先于默认值），连接串里的 `allowPublicKeyRetrieval` 目前是备用项，换环境时可能需要。

### 2.1.1 初始化脚本

| 场景 | 脚本 |
|---|---|
| 全新环境 | `sql/schema.sql`（含 8 张表、视图、索引、触发器、演示数据） |
| 从 Lab 14 模型升级 | `sql/migration_01_app_columns.sql` → `sql/migration_02_staff.sql` |

应用账号没有 DDL 权限，所以脚本一律用 root 执行：

```bat
mysql -u root -p --default-character-set=utf8mb4 < sql\schema.sql
```

触发器以 `DEFINER=root` 创建，应用账号插数据时触发器仍按 root 权限执行——这是刻意留的：
应用层没有 DDL 权限，但数据库层的兜底约束照样生效。

演示账号 `admin / admin123`，`STAFF` 表里只存 SHA-256（`SHA2('admin123',256)`），明文不在库里也不在仓库里。

### 2.2 连接串

```text
jdbc:mysql://127.0.0.1:3306/restaurant_db?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true
```

| 参数 | 作用 |
|---|---|
| `useUnicode` + `characterEncoding=utf8` | 中文不乱码 |
| `serverTimezone=Asia/Shanghai` | MySQL 8 时区表不认 `CST` |
| `useSSL=false` | 本地连接跳过 SSL 握手 |
| `allowPublicKeyRetrieval=true` | 兼容 `caching_sha2_password` 首次认证 |

配置文件：复制 `db.properties.example` 为 `db.properties` 再填密码。实现阶段该文件放在 `src/main/resources/`。

---

## 3. JDK 与 Maven

`pom.xml` 目标版本是 Java 8，Spring 5.3 也是 JDK 8 时代的产物。用更高版本 JDK 编译会报 `Source option 8 is no longer supported`，运行期还可能抛与业务无关的字节码增强异常。

IDE 中需要确认三处都指向 JDK 8：Project SDK、Maven Runner 的 JRE、Tomcat 运行配置的 JRE。只配一处不够。

Maven 使用阿里云镜像（`settings.xml` 中 `<mirrorOf>central</mirrorOf>`），否则首次构建的依赖下载会很慢。

---

## 4. Tomcat

必须用 **9.x**：Tomcat 9 提供 `javax.servlet.*`，Tomcat 10/11 已改为 `jakarta.servlet.*`，与本项目的 Spring 5.3、`javax.servlet-api 4.0.1` 不兼容，启动即 `ClassNotFoundException: javax.servlet.Servlet`。

使用解压版而非 `.exe` 安装程序：安装程序会注册成系统服务常驻 8080 端口，与 IDE 的启动冲突，且卸载残留。

```bat
set CATALINA_HOME=<Tomcat 解压目录>
set JAVA_HOME=<JDK 8 目录>
%CATALINA_HOME%\bin\catalina.bat run
```

部署形态为 `war exploded`，上下文路径 `/`，访问地址 `http://localhost:8080/`。

---

## 5. 编码

本机控制台默认 GBK，中文输出会乱码。三处要统一为 UTF-8：

1. 源码与资源文件编码（IDE 的 File Encodings 全部设为 UTF-8）
2. Maven 构建参数 `-Dfile.encoding=UTF-8`
3. Java 运行参数的 VM Options 同样加 `-Dfile.encoding=UTF-8`

`pom.xml` 中保留 `<project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>`。

---

## 6. 怎么确认环境是对的

逐条执行，全部通过才算环境可用：

| # | 动作 | 通过标准 |
|---|---|---|
| 1 | `mvn -v` | Maven 3.9.16，Java 1.8.0_504 |
| 2 | `mvn clean package` | `BUILD SUCCESS`，`target/` 下生成 war |
| 3 | `mysql -u restaurant_app -p -e "select 1"` | 返回 1 |
| 4 | 启动 Tomcat 后访问 `http://localhost:8080/` | 出现 Tomcat 欢迎页 |
| 5 | 部署本项目 war 后访问 `/` | 页面正常，中文不乱码 |
| 6 | `git push` 后刷新仓库页面 | 能看到本次提交 |

第 2 与第 5 条要一起看：能打包不等于能部署，能部署不等于页面编码对。

---

## 7. 常见故障

| 现象 | 原因 | 处理 |
|---|---|---|
| `ClassNotFoundException: javax.servlet.Servlet` | Tomcat 版本是 10/11 | 换 9.x |
| `Public Key Retrieval is not allowed` | 认证插件为 `caching_sha2_password` | 连接串加 `allowPublicKeyRetrieval=true` |
| `Unknown or incorrect time zone` | 时区写成了 `CST` | 用 `serverTimezone=Asia/Shanghai` |
| `Source option 8 is no longer supported` | 用高版本 JDK 编译 | 三处 JRE 都指向 JDK 8 |
| 中文变成 `???` | 控制台或连接缺编码设置 | 见第 5 节 |
| 8080 端口被占用 | 装过安装版 Tomcat 注册了服务 | 用解压版，或改 `server.xml` 端口 |
| `Access denied for user 'restaurant_app'` | 账号没建 / 密码不符 / 主机不匹配 | 重跑 2.1 的 SQL |
