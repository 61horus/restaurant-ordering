# 开发日志

> 每天收工前写五行。这份日志是讲解稿的素材，也是"本人确认过"的证据。
> 标注 `[AI]` 的条目由 AI 协助完成，**本人需要复核后在下面补一句自己的理解**。

---

## 2026-12-14（D1：环境与骨架）

**做了什么**

- 应用版 schema 迁移：`MENU_ITEM.is_available`、`RESERVATION.end_time`、`RESERVATION.status`、`ORDERS.status`、索引 `(table_id, start_time)`，触发器改为按 `end_time` 判断。
- Maven war 骨架：`pom.xml`、`web.xml`、`index.jsp`、`mybatis-config.xml`、`log4j.properties`。
- MyBatis 冒烟：`CustomerMapper` 两条查询 + JUnit 测试通过（`CUSTOMER rows = 8`）。
- 自检页 `/health`：Servlet 调 MyBatis 打出行数，证明 JDBC 链路通。

**卡在哪** `[AI]`

迁移脚本跑完做边界验证时，用 `delete from RESERVATION where customer_id = 4` 清理测试数据，结果把一条**原有**演示数据也删了（原有预约里恰好有 customer_id=4 的行）。

**怎么改的** `[AI]`

先用 `mysqldump` 备份过（`_backup/restaurant_db_before_v2.sql`），整库还原后重跑迁移，8 条预约恢复。教训：清理测试数据要按**本次插入的主键或时间范围**删，不能按业务字段删——测试行和真实行可能共享同一个业务值。

**下次注意**

改表之前先备份，这不是形式；验证用的插入要能精确回滚（记下自增主键，按主键删）。

**本人待确认**（睡觉去了，醒来请逐条确认）

1. `RESERVATION.end_time` 为什么必须有？——提示：原模型把 2 小时写死在触发器里，规则进了代码没进数据。
2. `(table_id, start_time)` 索引是给谁用的？——提示：不是给查询页面，是给事务里的加锁查询。
3. 为什么 `SqlSessionFactory` 只建一次、`SqlSession` 每次新开？——提示：一个持连接池，一个是一次会话，后者不线程安全。
4. 触发器已经能拦冲突，为什么 Service 层还要再判一次？——提示：触发器给不出可读的冲突信息，也拦不住"先查后插"的业务场景。

---

## 2026-12-15（D2：数据层与空桌查询）

**做了什么** `[AI]`

- 5 张表的 Mapper：`Customer`、`DiningTable`、`Category`、`MenuItem`、`Reservation`（订单两张表等 D4 再建）。
- 空桌查询 `DiningTableMapper.findAvailable`：座位数够 + `NOT EXISTS` 相交预约。
- 页面 `/tables`：日期时段人数表单、可用桌、全部桌位、当天有效预约。
- 8 个测试全过；接口实测：18:00—20:00 排除 T01/T03，20:00—22:00 放行 T01。

**卡在哪**

页面上要区分「还没点查询」和「查了但没空桌」，但 JSP 的 `${empty available}` 把 **null 和空集合当成一回事**——首次进入页面时会误报"这个时段没有可用桌位"。

**怎么改的**

另加一个 `queryText` 属性：只有参数校验通过、真的查过了才设置它。JSP 用 `c:if test="${not empty queryText}"` 决定要不要显示结果区，再用 `empty available` 区分"一张都没有"。**"没查"和"查了是空"是两个状态，不能共用一个变量。**

**下次注意** `[AI]`

`is_available` 映射到 `isAvailable` 是个坑：MyBatis 从 setter `setIsAvailable` 推出属性名 `isAvailable`，下划线转驼峰后正好对上；但如果 POJO 把 getter 写成 `isAvailable()`、字段写成 `available`，映射就会静默变成 null。所以 `MenuItemMapperTest` 里专门断言 `getIsAvailable() != null`。

**本人待确认**

1. 为什么用 `NOT EXISTS` 而不是 `NOT IN (SELECT ...)`？——提示：子查询里有 NULL 时 `NOT IN` 会整体变假；另外 `NOT EXISTS` 能走索引、遇空即停。
2. 为什么首尾相接（已有 18:00—20:00，新查 20:00—22:00）不算冲突？——提示：看判定式里的 `<`，什么时候该用 `<=`。
3. 为什么只算 `BOOKED` / `ARRIVED`，不算 `CANCELLED` / `NO_SHOW`？——提示：状态机里"占用"这一档包含谁。
4. 为什么 JSP 放在 `WEB-INF/views/` 而不是 `webapp/` 根目录？——提示：`WEB-INF` 下的东西浏览器直接访问不到，只能由 Servlet forward 进来。

---

## 2026-12-18（D3：预约冲突，核心一天）

**做了什么** `[AI]`

- 引入 Spring：`applicationContext.xml`（数据源、`SqlSessionFactoryBean`、`MapperScannerConfigurer`、事务管理器）、`ContextLoaderListener`、`@Service` + `@Transactional`。
- 删掉手写的 `MyBatisUtils`：数据源和 `SqlSession` 的生命周期交给 Spring，一个应用只保留一个连接池。
- `ReservationService.book`：粒度（R3）→ 锁桌位行 → 座位数（R4）→ 查冲突（R2）→ 插入，全在一个事务里。
- 页面：`/tables` 加预约表单，`POST /book` 提交后重定向（PRG），结果用 session flash 显示一次。
- 测试从 8 个涨到 17 个，全部跑在 Spring 容器里；含并发用例与触发器兜底用例。
- **接口实测**：18:00 成功 → 再订 18:00 拒绝（带预约号）→ 19:59 拒绝（粒度）→ 19:00 拒绝（重叠）→ 99 人拒绝（座位）→ 20:00 成功（首尾相接）。

**卡在哪（两个真坑）**

**坑一：`${username}` 被解析成了 Windows 账号。** 测试全部报 `Access denied for user 'pan'@'localhost'`，看起来像密码错。实际是 `db.properties` 的键叫 `username`，Spring 的占位符解析不到时会**回退到系统属性**，而 `username` 正好被环境注入成了当前系统账号。

改法：键名加前缀 `jdbc.username`，同时 `system-properties-mode="NEVER"` 关掉回退。**通用名（username/password/host）做配置键，迟早撞车。**

**坑二：`@Transactional` 静默不生效。** `ReservationService` 只是普通类、没实现接口，而 Spring 默认用 JDK 动态代理（只能代理接口），`proxy-target-class` 为 false 时压根不创建代理——**代码照跑，事务不存在，一句报错都没有**。

改法：`<tx:annotation-driven proxy-target-class="true"/>` 改用 CGLIB，并加了断言 `AopUtils.isCglibProxy(service)` 把这个前提钉死。

**怎么确认并发用例不是摆设**

把 `FOR UPDATE` 从 `lockById` 里删掉，只跑并发用例：

```text
同一时段只允许一个成功 expected:<1> but was:<2>
```

恢复后 17 个用例全绿。**一个没被证伪过的并发测试不值得相信**——它必须在你偷偷去掉锁的时候红给你看。

**下次注意**

`FOR UPDATE` 锁的是**已经存在的行**。新时段往往一条预约都没有，锁预约行等于什么也没锁；所以锁的是桌位行（`DINING_TABLE`），它天然存在。顺序必须是「先锁后查」，先查后锁等于没锁。

**本人待确认**

1. 为什么锁桌位行，而不是锁预约行？——提示：`FOR UPDATE` 对不存在的行无能为力。
2. 为什么 `book()` 里冲突检查要在拿到锁**之后**？——提示：先查后锁，两个线程会同时查到"无冲突"。
3. 触发器已经能拦重叠，Service 为什么还要判一次？——提示：触发器给不出"和哪一条冲突"这种可读信息，也挡不住先查后插。
4. `proxy-target-class="true"` 不加会怎样？为什么会**静默**失败？——提示：JDK 动态代理只能代理接口。
5. A2 为什么改成用 19:30 验重叠，而不是 19:59？——提示：19:59 会被 R3 粒度规则先拒，用例会以错误的理由通过。
