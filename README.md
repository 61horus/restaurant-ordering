# 餐厅点餐预约系统

单门店餐厅的点餐与订座系统。前台订桌、服务员开单、店长维护菜品，顾客不注册、只按手机号登记。

> 当前状态：**文档阶段，尚无可运行程序**。本仓库随课程逐章推进，进度见下方「当前进度」。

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
| F3 结账 | 订单号 | 标记已付，金额 = Σ(数量 × 快照单价)，保留两位小数 |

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
- [ ] 订单两张表的 Mapper
- [ ] 开单点菜与单价快照
- [ ] 结账
- [ ] 登录
- [ ] Spring MVC 页面（目前仍是 Servlet + JSP）

## 与数据库课程作业的关系

数据模型（7 表、26 属性、ER 图、约束设计）来自本人数据库课程 Lab 14 的作业，本仓库沿用它作为起点。

**本课程的工作量与判据都在应用层**：预约冲突的并发处理、单价快照、结账事务、登录与角色、页面与接口。数据模型只是地基，不是本次成果。

## 仓库结构

```text
README.md                    项目入口
docs/requirements.md         功能、规则、验收、边界
docs/plan.md                 阶段划分与逐日任务
docs/environment.md          开发环境与验证方法
docs/devlog.md               开发日志（每天五行）
sql/schema.sql               应用版建库建表脚本（全新环境）
sql/migration_01_app_columns.sql  从 Lab 14 模型升级的增量脚本
src/main/java/               源码（pojo / mapper / service / web）
src/main/resources/          applicationContext.xml、mybatis-config.xml、Mapper XML、日志配置
src/main/webapp/             index.jsp 自检页、web.xml、WEB-INF/views/*.jsp
db.properties.example        连接配置模板（真实密码不进仓库）
.gitignore
```

## 本地启动

```bat
mvn clean package          # 编译 + 跑冒烟测试 + 打 war
# 把 target/restaurant-ordering.war 放进 Tomcat 的 webapps，或直接用 IDE 的 Tomcat 配置
```

打开 `/` 是环境自检页，`/health` 会真正查一次数据库并打出行数。

## 环境（摘要）

JDK 8 / Maven 3.9.16 / MySQL 8.0.39 / Tomcat 9.0.125 / Spring 5.3.39 / MyBatis 3.5.13。

详细版本、数据库账号权限、启动与验证步骤见 [docs/environment.md](docs/environment.md)。

## 说明：AI 协作

本项目的需求梳理、代码编写和排错过程中使用过 AI 协助，需求与结论由本人核对后写入仓库。阶段说明会写明 AI 协助了什么、本人确认或修正了什么，不上传聊天记录。真实密码与私人令牌不进仓库。
