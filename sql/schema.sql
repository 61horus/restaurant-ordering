-- ======================================================================
-- 餐厅点餐预约系统 · 应用版 schema（v2）
-- 课程：Java EE 轻量级框架应用实战　　学号 24046523　陆一睿
--
-- 与数据库课 Lab 14 的 7 表模型相比，本版做了四处改动（原因见 docs/requirements.md 第 6 节）：
--   1. MENU_ITEM.is_available     承载"售完"，原模型没有这一列
--   2. RESERVATION.end_time       占用截止时间，原模型把 2 小时写死在触发器里
--   3. RESERVATION.status / ORDERS.status   状态列，取消不再靠删行
--   4. 索引 (table_id, start_time)  冲突判定按桌位+时间过滤，没有它会锁大范围
--
-- 全新环境运行：mysql -u root -p --default-character-set=utf8mb4 < sql/schema.sql
-- 已有 Lab 14 数据库请改用 migration_01_app_columns.sql（保留原有数据）
-- ======================================================================
SET NAMES utf8mb4;

DROP DATABASE IF EXISTS restaurant_db;
CREATE DATABASE restaurant_db
  CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE restaurant_db;

-- ① 顾客
CREATE TABLE CUSTOMER (
  customer_id INT         NOT NULL AUTO_INCREMENT,
  name        VARCHAR(50) NOT NULL COMMENT '顾客姓名',
  phone       CHAR(11)    NOT NULL COMMENT '手机号，已存在的手机号不重复建档',
  CONSTRAINT pk_customer       PRIMARY KEY (customer_id),
  CONSTRAINT uq_customer_phone UNIQUE (phone)
) ENGINE=InnoDB COMMENT='顾客';

-- ② 桌位
CREATE TABLE DINING_TABLE (
  table_id   INT         NOT NULL AUTO_INCREMENT,
  table_no   VARCHAR(10) NOT NULL COMMENT '桌号，如 A3',
  seat_count TINYINT     NOT NULL COMMENT '座位数',
  CONSTRAINT pk_dining_table PRIMARY KEY (table_id),
  CONSTRAINT uq_table_no     UNIQUE (table_no),
  CONSTRAINT chk_seat        CHECK (seat_count BETWEEN 1 AND 20)
) ENGINE=InnoDB COMMENT='桌位';

-- ③ 菜品分类
CREATE TABLE CATEGORY (
  category_id   INT         NOT NULL AUTO_INCREMENT,
  category_name VARCHAR(30) NOT NULL,
  CONSTRAINT pk_category      PRIMARY KEY (category_id),
  CONSTRAINT uq_category_name UNIQUE (category_name)
) ENGINE=InnoDB COMMENT='菜品分类';

-- ④ 菜品
CREATE TABLE MENU_ITEM (
  menu_item_id INT           NOT NULL AUTO_INCREMENT,
  category_id  INT           NOT NULL,
  item_name    VARCHAR(50)   NOT NULL,
  price        DECIMAL(10,2) NOT NULL COMMENT '当前售价；历史账单看 ORDER_ITEM.unit_price',
  is_available TINYINT(1)    NOT NULL DEFAULT 1 COMMENT '1=在售 0=售完',
  CONSTRAINT pk_menu_item       PRIMARY KEY (menu_item_id),
  CONSTRAINT chk_price          CHECK (price > 0),
  CONSTRAINT fk_item_category   FOREIGN KEY (category_id)
      REFERENCES CATEGORY (category_id)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB COMMENT='菜品';

-- ⑤ 订单
CREATE TABLE ORDERS (
  order_id   INT      NOT NULL AUTO_INCREMENT,
  table_id   INT      NOT NULL,
  order_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  is_paid    BOOLEAN  NOT NULL DEFAULT FALSE COMMENT '结账标记',
  status     VARCHAR(16) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN=进行中 PAID=已结账 CANCELLED=已取消',
  CONSTRAINT pk_orders        PRIMARY KEY (order_id),
  CONSTRAINT chk_order_status CHECK (status IN ('OPEN','PAID','CANCELLED')),
  CONSTRAINT fk_order_table   FOREIGN KEY (table_id)
      REFERENCES DINING_TABLE (table_id)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB COMMENT='订单';

-- ⑥ 订单项（订单 1—N 菜品，单价做快照）
CREATE TABLE ORDER_ITEM (
  item_id      INT           NOT NULL AUTO_INCREMENT,
  order_id     INT           NOT NULL,
  menu_item_id INT           NOT NULL,
  quantity     SMALLINT      NOT NULL,
  unit_price   DECIMAL(10,2) NOT NULL COMMENT '下单时刻的单价快照，写入后不改',
  CONSTRAINT pk_order_item    PRIMARY KEY (item_id),
  CONSTRAINT uq_order_dish    UNIQUE (order_id, menu_item_id),
  CONSTRAINT chk_qty          CHECK (quantity > 0),
  CONSTRAINT fk_oi_order      FOREIGN KEY (order_id)
      REFERENCES ORDERS (order_id)
      ON UPDATE CASCADE ON DELETE CASCADE,
  CONSTRAINT fk_oi_item       FOREIGN KEY (menu_item_id)
      REFERENCES MENU_ITEM (menu_item_id)
      ON UPDATE CASCADE ON DELETE RESTRICT
) ENGINE=InnoDB COMMENT='订单项';

-- ⑦ 预约（顾客 M—N 桌位）
CREATE TABLE RESERVATION (
  reservation_id INT         NOT NULL AUTO_INCREMENT,
  customer_id    INT         NOT NULL,
  table_id       INT         NOT NULL,
  start_time     DATETIME    NOT NULL COMMENT '开始时间，30 分钟整数倍',
  end_time       DATETIME    NOT NULL COMMENT '截止时间，必须晚于开始时间',
  party_size     TINYINT     NOT NULL,
  status         VARCHAR(16) NOT NULL DEFAULT 'BOOKED'
      COMMENT 'BOOKED=已订 ARRIVED=已到店 CANCELLED=已取消 NO_SHOW=未到',
  CONSTRAINT pk_reservation     PRIMARY KEY (reservation_id),
  CONSTRAINT chk_party          CHECK (party_size > 0),
  CONSTRAINT chk_res_range      CHECK (end_time > start_time),
  CONSTRAINT chk_res_status     CHECK (status IN ('BOOKED','ARRIVED','CANCELLED','NO_SHOW')),
  CONSTRAINT fk_res_customer    FOREIGN KEY (customer_id)
      REFERENCES CUSTOMER (customer_id)
      ON UPDATE CASCADE ON DELETE RESTRICT,
  CONSTRAINT fk_res_table       FOREIGN KEY (table_id)
      REFERENCES DINING_TABLE (table_id)
      ON UPDATE CASCADE ON DELETE RESTRICT,
  -- 冲突判定按 (桌位, 开始时间) 过滤；没有这个索引，事务里的加锁查询会扫大范围
  INDEX idx_res_table_start (table_id, start_time)
) ENGINE=InnoDB COMMENT='预约';

-- ⑧ 同一桌位同一时段不许被两个人订到
--    MySQL 没有区间排他约束，这里用触发器兜底，防止绕过应用直接写库。
--    业务判定在 Service 层做（能返回可读的冲突信息），两者不冲突。
DELIMITER //
CREATE TRIGGER trg_reservation_no_overlap
BEFORE INSERT ON RESERVATION
FOR EACH ROW
BEGIN
  DECLARE clash INT DEFAULT 0;

  SELECT COUNT(*) INTO clash
  FROM   RESERVATION r
  WHERE  r.table_id = NEW.table_id
    AND  NEW.start_time < r.end_time
    AND  r.start_time  < NEW.end_time;

  IF clash > 0 THEN
    SIGNAL SQLSTATE '45000'
      SET MESSAGE_TEXT = '该桌位在这段时间已被预约';
  END IF;
END//
DELIMITER ;

-- ⑨ 结账与营业额用视图
CREATE OR REPLACE VIEW v_OrderSummary AS
SELECT o.order_id,
       t.table_no,
       o.order_time,
       o.status,
       o.is_paid,
       COUNT(oi.item_id)                        AS item_kinds,
       COALESCE(SUM(oi.quantity * oi.unit_price), 0.00) AS total_amount
FROM   ORDERS o
JOIN   DINING_TABLE t ON t.table_id = o.table_id
LEFT JOIN ORDER_ITEM oi ON oi.order_id = o.order_id
GROUP  BY o.order_id, t.table_no, o.order_time, o.status, o.is_paid;

-- ⑩ 员工账号（登录用）。密码只存 SHA-256，明文不进库也不进仓库。
CREATE TABLE STAFF (
  staff_id      INT         NOT NULL AUTO_INCREMENT,
  username      VARCHAR(32) NOT NULL,
  password_hash CHAR(64)    NOT NULL COMMENT 'SHA-256 十六进制；生产应换 bcrypt/Argon2 并加盐',
  display_name  VARCHAR(32) NOT NULL,
  role_name     VARCHAR(16) NOT NULL DEFAULT 'WAITER' COMMENT 'MANAGER/WAITER/RECEPTION',
  CONSTRAINT pk_staff          PRIMARY KEY (staff_id),
  CONSTRAINT uq_staff_username UNIQUE (username),
  CONSTRAINT chk_staff_role    CHECK (role_name IN ('MANAGER','WAITER','RECEPTION'))
) ENGINE=InnoDB COMMENT='员工账号';

-- ======================================================================
-- 演示数据（仅用于本地演示与验收场景，不是真实业务数据）
-- ======================================================================

INSERT INTO STAFF (username, password_hash, display_name, role_name) VALUES
  ('admin', SHA2('admin123', 256), '值班经理', 'MANAGER');

INSERT INTO CUSTOMER (name, phone) VALUES
  ('张小雨', '13800000001'),
  ('李静',   '13800000002'),
  ('王伟',   '13800000003'),
  ('陈晨',   '13800000004');

INSERT INTO DINING_TABLE (table_no, seat_count) VALUES
  ('A1', 2), ('A2', 2), ('A3', 4), ('A4', 4), ('B1', 6), ('B2', 8);

INSERT INTO CATEGORY (category_name) VALUES
  ('凉菜'), ('热菜'), ('主食'), ('饮品');

INSERT INTO MENU_ITEM (category_id, item_name, price) VALUES
  (1, '拍黄瓜',   12.00),
  (1, '口水鸡',   28.00),
  (2, '宫保鸡丁', 48.00),
  (2, '水煮鱼',   88.00),
  (2, '红烧肉',   58.00),
  (3, '蛋炒饭',   18.00),
  (3, '手工面',   16.00),
  (4, '酸梅汤',    8.00);

-- 一张已结账订单、一张进行中订单，用于演示单价快照与结账
INSERT INTO ORDERS (table_id, order_time, is_paid, status) VALUES
  (3, '2026-12-01 12:10:00', TRUE,  'PAID'),
  (5, '2026-12-02 18:30:00', FALSE, 'OPEN');

INSERT INTO ORDER_ITEM (order_id, menu_item_id, quantity, unit_price) VALUES
  (1, 4, 1, 88.00),
  (1, 6, 2, 18.00),
  (2, 3, 1, 48.00),
  (2, 8, 3,  8.00);

INSERT INTO RESERVATION (customer_id, table_id, start_time, end_time, party_size, status) VALUES
  (1, 3, '2026-12-20 18:00:00', '2026-12-20 20:00:00', 3, 'BOOKED'),
  (2, 5, '2026-12-20 19:00:00', '2026-12-20 21:00:00', 6, 'BOOKED');
