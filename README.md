# 餐厅点餐预约系统

单门店餐厅的点餐与订座系统。前台订桌、服务员开单、店长维护菜品，顾客不注册、只按手机号登记。

> 当前状态：**三个核心功能已可运行，A1–A6 验收已完成**。验收记录见 [docs/acceptance.md](docs/acceptance.md)，进度见下方「当前进度」。

---

## 这个系统解决什么问题

两个具体困难，不是"管理麻烦"这种空话：

1. **同一张桌子在同一时段被两拨客人订到。** 前台靠纸本和微信聊天记录订桌，两个人同时问"今晚七点还有没有桌"，答复都是"有"。撞单只能当场道歉。
2. **菜谱隔天调价，旧账单跟着变。** 结账时按当前菜价重算，老板翻上周的账发现金额和客人手里的单子对不上，谁也说不清。

## 谁在使用

| 角色 | 做什么 |
|---|---|
| 前台 | 查某天某时段的空桌、给顾客订桌、结账 |
| 服务员 | 给桌号开单、按菜品点菜加菜 |
| 店长 | 维护菜品分类与菜价、标记售完、看当天营业额 |
| 顾客 | **不登录**，只由前台按手机号登记；同一手机号不重复建档 |

## 三个核心功能

| 功能 | 输入或操作 | 系统应产生的结果 |
|---|---|---|
| F1 预约占桌 | 桌号、开始时间、用餐人数 | 不冲突则新增预约并返回预约号；冲突则拒绝并指出与哪一条预约冲突 |
| F2 开单点菜 | 桌号、菜品、数量 | 新增订单项，同时写入**下单时刻的单价快照**；此后改菜价不影响已开订单 |
| F3 结账 | 订单号 | 标记已付，金额 = Σ(数量 × 快照单价)，保留两位小数；重复结账被拒 |
| F4 菜品维护 | 菜品、上架/停售 | 停售只影响新订单，已开的单按快照价继续算 |

## 本期不做的

员工排班与细粒度数据权限、退款、定金、外卖、库存管理、多门店、会员积分、桌位合并。

每一条都要再加实体和状态机，超出一次课程项目的范围。范围变化时在 `docs/requirements.md` 里明确写出来，不悄悄扩散。

## 当前进度

- [x] 需求、规则与验收场景（`docs/requirements.md`）
- [x] 数据模型：7 张表、26 个属性（沿用数据库课 Lab 14 的模型，见需求文档第 6 节）
- [x] 开发环境说明（`docs/environment.md`）
- [x] 应用版 schema：补 `is_available` / `end_time` / `status` 与冲突索引（`sql/`）
- [x] 工程骨架：Maven war + 自检页 + MyBatis 冒烟（`CUSTOMER` 一条链路打通）
- [x] 数据层：顾客 / 桌位 / 分类 / 菜品 / 预约 五张表的 Mapper 与查询
- [x] 查空桌页面 `/tables`：按时段与人数过滤，排除占用中的预约
- [x] Spring 容器与事务：`applicationContext.xml`、`@Transactional`、CGLIB 代理
- [x] 预约下单与冲突判定：事务内锁桌位行 + 重叠判定 + 触发器兜底
- [x] 预约页面：`POST /book` 提交、重定向、flash 提示
- [x] 订单两张表的 Mapper（含 `<collection>` 嵌套结果映射）
- [x] 开单点菜与单价快照、同菜合并
- [x] 结账：金额汇总、冻结、重复结账被拒
- [x] 登录：`STAFF` 表 + 拦截器 + 会话
- [x] 迁移到 Spring MVC：`DispatcherServlet` + `@Controller` + 视图解析 + 拦截器
- [x] 菜品上架 / 停售
- [x] 统一编码、错误页、页面收口
- [x] 验收记录 A1–A6（`docs/acceptance.md`）

### 尚未完成

- 退款与撤销结账：没有支付流水表，现在只能结账，退不了。
- 按钮级权限：任何登录员工都能停售菜品、结账；`role_name` 列留着但没用。
- 分页与报表：订单列表没有分页，"当天营业额"要从视图里手查。
- 顾客端：顾客不登录，全部由前台代操作。

### 下一步准备做什么

1. 补支付流水表，把"结账"和"收款记录"拆开，才有退款可谈。
2. 按 `role_name` 分菜单与按钮，至少让店长和服务员看到的操作不同。
3. 订单列表加分页，接上已有的 `v_OrderSummary` 视图做当天营业额页。
4. 补 IDEA 本地运行配置说明（现在只有命令行 Maven + Tomcat 的跑法）。

## 与数据库课程作业的关系

数据模型（7 表、26 属性、ER 图、约束设计）来自本人数据库课程 Lab 14 的作业，本仓库沿用它作为起点。

**本课程的工作量与判据都在应用层**：预约冲突的并发处理、单价快照、结账事务、登录与角色、页面与接口。数据模型只是地基，不是本次成果。

## 仓库结构

```text
README.md                    项目入口
docs/requirements.md         功能、规则、验收、边界
docs/acceptance.md           A1–A6 的实际执行记录（条件/步骤/预期/实际/结论）
docs/plan.md                 阶段划分与逐日任务
docs/environment.md          开发环境与验证方法
docs/devlog.md               开发日志（每天五行）
sql/schema.sql               应用版建库建表脚本（全新环境，含 STAFF）
sql/migration_01_app_columns.sql  从 Lab 14 模型升级的增量脚本
sql/migration_02_staff.sql   员工账号表的增量脚本
src/main/java/               源码（pojo / mapper / service / web）
src/main/resources/          applicationContext.xml、spring-mvc.xml、mybatis-config.xml、Mapper XML
src/main/webapp/WEB-INF/     web.xml、views/*.jsp（JSP 一律放在 WEB-INF 下，不能直接访问）
db.properties.example        连接配置模板（真实密码不进仓库）
.gitignore
```

## 本地启动

```bat
mvn clean test             # 25 个用例，含并发与事务回滚
mvn clean package          # 打 war
:: 把 target/restaurant-ordering.war 放进 Tomcat 的 webapps
```

打开 `http://127.0.0.1:8080/restaurant-ordering/`，用 `admin / admin123` 登录。
`/health` 不需要登录，会真查一次数据库并打出行数。

页面：`/tables` 查空桌与预约、`/order` 开单点菜结账、`/menu` 上架停售。

## 一次请求经过哪些层

以「加菜」为例，从浏览器点到数据库：

```text
浏览器 POST /order/add
  ① LoginInterceptor.preHandle        没登录就跳 /login，带原地址
  ② OrderController.add()             接参数、调 Service、决定重定向到哪
  ③ OrderService.addItem()            @Transactional 开始事务
       → OrderMapper.lockById()         SELECT … FOR UPDATE 锁订单行
       → MenuItemMapper.findById()      取菜价，判停售
       → OrderItemMapper.insert()       写入 unit_price 快照
  ④ 事务提交，返回 OrderResult（失败也是返回值，不抛异常）
  ⑤ 重定向 GET /order?orderId=…        PRG，刷新不重复提交
  ⑥ order.jsp                         渲染 detail ＋ items
```

MyBatis 参数绑定只有三种写法，代码里都能找到实例：
`#{orderId}` 单个基本类型、`@Param("orderId")` 多参数、`parameterType` 传对象取属性。

结果变成对象走的是另一条路，有四种情况，都能在 Mapper XML 里指出位置：

| 情况 | 怎么映射 | 实例 |
|---|---|---|
| 列名与属性名一致 | 靠 `mapUnderscoreToCamelCase` 自动转：`table_id` → `tableId` | `MenuItemMapper.findById` |
| 列名与属性名不一致 | `<resultMap>` 显式写 property ↔ column | `OrderMapper.orderMap` |
| 一个对象含子集合 | `<resultMap>` 里嵌 `<collection>`，靠 `<id>` 决定哪些行折叠进同一个对象 | `OrderMapper.detailMap`（订单 + 明细一条 SQL 取回） |
| 单列聚合 | `resultType` 直接是基本类型或 `BigDecimal` | `OrderItemMapper.sumAmount` |

关键一条：`<collection>` 里不写 `<id>`，MyBatis 分不清哪些行属于同一条明细，
要么合并错，要么每条明细都变成一个独立对象。`LEFT JOIN` 在"订单没有明细"时还会造出一行全 `null` 的假明细，
`OrderService.detail()` 用 `removeIf(item -> item.getItemId() == null)` 把它剔掉。

## 已知缺口

密码只存 SHA-256 无盐、无按钮级权限、无支付流水与退款、无分页与导出、页面样式内联。
逐条原因见 [docs/acceptance.md](docs/acceptance.md) 第 9 节。

## 环境（摘要）

JDK 8 / Maven 3.9.16 / MySQL 8.0.39 / Tomcat 9.0.125 / Spring 5.3.39 / MyBatis 3.5.13。

详细版本、数据库账号权限、启动与验证步骤见 [docs/environment.md](docs/environment.md)。

## 说明：AI 协作

本项目的需求梳理、代码编写和排错过程中使用过 AI 协助，需求与结论由本人核对后写入仓库。阶段说明会写明 AI 协助了什么、本人确认或修正了什么，不上传聊天记录。真实密码与私人令牌不进仓库。
