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

---

## 2026-12-18（D4：开单点菜与单价快照）

**做了什么**

- `ORDER`/`ORDER_ITEM` 两张表的 Mapper：开单、查进行中订单、锁订单行、写明细、累加数量、汇总金额。
- `OrderDetail` + `<collection>` 嵌套结果映射：一条 SQL 取回订单与明细，避免 N+1。
- `OrderService`：开单（一桌一单）、加菜（停售拦截、同菜合并、写快照价）、详情。
- 页面 `/order`：开单、明细、合计、加菜、结账入口。
- `OrderServiceTest` 8 个用例，覆盖快照价、改价不影响历史、同菜合并、停售拒绝。

**卡在哪** `[AI]`

1. **`${detail.isOpen}` 报 500。** JavaBean 属性名由 getter 决定，`isOpen()` 对应的属性叫 `open`，
   EL 里写 `isOpen` 会去找 `getIsOpen()`，找不到就抛异常。改成 `${detail.open}`。
   同理 `${detail.isPaid}` 能work是因为 getter 恰好叫 `getIsPaid()` —— 这不是"对"，只是碰巧。
2. **`<c:if>` 塞进 HTML 标签属性里，JSP 解析报"结束标签不对称"。** 标签体里拼属性是模板文本，
   解析器很容易错位。改成 EL 三元：`<option value="…" ${m.isAvailable ? '' : 'disabled'}>`。
3. **用 PowerShell 改 JSP，中文全变乱码。** `Get-Content`/`Set-Content` 在中文 Windows 上默认按 GBK 读写，
   UTF-8 文件读进来就已经是乱码，写回去把乱码固化，还顺带写坏了一个 `</c:if>`。
   教训：UTF-8 文本用编辑器读写，不要用默认编码的 shell 管道。

**怎么确认快照是对的**

把订单里的菜价从 48 改成 999，订单金额仍是 64.00；还原后菜价回到 48。用例里也有一模一样的断言，
所以这不是手工碰巧看到的结果。

**下次注意**

`LEFT JOIN` 在"订单没有明细"时会造出一行全 `null` 的假明细，MyBatis 照样把它装进集合。
要么在 SQL 里过滤，要么在 Service 里按主键判空剔除（这里用 `removeIf(item -> item.getItemId() == null)`）。
集合映射里 `<id>` 必须写，否则 MyBatis 分不清哪些行属于同一条明细。

**本人待确认**

1. `ORDER_ITEM` 为什么非要存 `unit_price`，查询时 join 菜价不行吗？——提示：菜价会变，账单不能变。
2. 一行假明细是怎么来的？`<id>` 去掉会发生什么？——提示：行折叠靠主键。
3. 同菜合并在哪一层做？为什么不在页面上禁掉重复选择？——提示：页面可以绕过。

---

## 2026-12-19（D5：结账与登录）

**做了什么**

- `checkout()`：锁订单行 → 汇总 `Σ(数量 × 快照单价)` → `UPDATE … SET status='PAID' WHERE status='OPEN'`。
- 幂等：靠 UPDATE 的受影响行数判断，重复结账影响 0 行即拒绝，返回的金额为 `null`。
- `STAFF` 表 + `migration_02_staff.sql`（密码存 SHA-256，仓库无明文）、`AuthService`、`/login`、`LoginInterceptor`。
- `CheckoutResult`/`OrderResult`：业务拒绝是返回值，不是异常。

**卡在哪** `[AI]`

`staff` 表的列名一开始想叫 `role`，MySQL 8 里 `ROLE` 是保留字，直接建表报错，改成 `role_name`。

**为什么用"受影响行数"做幂等**

先查再改在并发下不成立：两个请求都查到 `OPEN`，都往下走。带条件的 UPDATE 由数据库保证只有一个能改到，
另一个拿到 0 行。**判断依据来自数据库的返回，而不是自己刚才读到的状态。**

**下次注意**

登录成功后换一个新会话（`invalidate()` 再 `getSession(true)`），防会话固定攻击；
失败提示不区分"用户不存在"和"密码错"，避免泄露账号是否存在。

**本人待确认**

1. 幂等为什么不能"先 SELECT 状态再 UPDATE"？——提示：读到的状态随时会过期。
2. 拦截器和过滤器差在哪？为什么登录用拦截器？——提示：Filter 在 DispatcherServlet 之前。
3. SHA-256 不加盐的问题是什么？生产该用什么？

---

## 2026-12-21（D6 + D7：迁 Spring MVC、停售、验收与交付）

**做了什么**

- **Servlet 全换成 Spring MVC**：`DispatcherServlet` 映射 `/`，`spring-mvc.xml` 管 Controller 与视图解析，
  `applicationContext.xml` 仍是父容器管数据源/事务；`TablesController`、`OrderController`、`MenuController`、
  `AuthController`、`HealthController`、`HomeController` 替换掉三个 Servlet。
- 菜品上架/停售页 `/menu`，停售只拦新下单。
- `CharacterEncodingFilter` 统一 UTF-8，`error-page` 指向 `error.jsp`，JSP 全部收进 `WEB-INF/views`。
- `docs/acceptance.md`：A1–A6 的实际执行记录。

**卡在哪** `[AI]`

1. **`DispatcherServlet` 映射 `/` 之后，根目录的 `index.jsp` 再也访问不到**——`/` 的请求全进了前端控制器。
   把首页挪到 `WEB-INF/views/home.jsp`，加一个 `HomeController` 映射 `/`。
2. **重新部署后连续 404。** Tomcat 重新部署 war 有 20–40 秒窗口，期间容器自己回 404。
   必须轮询 `/health` 直到 200，不能拷完就测——否则会把"还没起来"误判成"代码错了"。
3. **首页和 `/tables` 的父子容器边界踩过一次**：把 `component-scan` 写成整个 `cn.luyirui.restaurant`
   会同时扫到 Service 和 Controller，Service 被创建两遍、事务代理对不上。最终是两个容器各扫各的包。

**验收结果**

A1–A6 全部通过，关键证据：可用桌位列表在有预约时确实少了 T03、次日同时段又出现；
重叠提交前后计数都是 2；菜价 48 → 999 订单金额仍是 64.00；停售后明细行数 0 → 0；
结账后加菜被拒且金额 96.00 不变。

`mvn clean test` 25 个用例全绿（新增 `OrderServiceTest` 8 个）。

**下次注意**

业务拒绝返回结果对象、系统故障抛异常，这条线不能糊：前者要显示给用户，后者要回滚并留日志。
两者都用异常，页面上就会出现"500 加一句人话"的割裂感。

**本人待确认**

1. 父容器和子容器各放什么？为什么 Controller 能注入 Service、反过来不行？
2. 为什么 JSP 必须放 `WEB-INF` 下？
3. A4 的金额如果改成"查询时现算菜价"，会怎么坏？用哪一句 SQL 能立刻发现？
4. 这四条规则里，哪一条是数据库层兜底、哪一条只能靠应用层？为什么不能全靠触发器？
