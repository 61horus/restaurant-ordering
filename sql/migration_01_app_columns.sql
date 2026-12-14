-- ======================================================================
-- 迁移 01：把数据库课 Lab 14 的 7 表模型升级为应用版（保留原有数据）
--
-- 只在"已经有 restaurant_db、且结构是 Lab 14 版"的库上执行，且只执行一次。
-- 全新环境请直接跑 schema.sql。
-- 运行：mysql -u root -p --default-character-set=utf8mb4 < sql/migration_01_app_columns.sql
--
-- 执行前已备份：见本机 _backup/restaurant_db_before_v2.sql
-- ======================================================================
SET NAMES utf8mb4;
USE restaurant_db;

-- ① 菜品：售完标记
ALTER TABLE MENU_ITEM
  ADD COLUMN is_available TINYINT(1) NOT NULL DEFAULT 1 COMMENT '1=在售 0=售完';

-- ② 预约：截止时间与状态
ALTER TABLE RESERVATION
  ADD COLUMN end_time DATETIME    NULL COMMENT '占用截止时间',
  ADD COLUMN status   VARCHAR(16) NOT NULL DEFAULT 'BOOKED' COMMENT 'BOOKED/ARRIVED/CANCELLED/NO_SHOW';

-- 原模型把"默认占 2 小时"写在触发器里，这里按同一口径补齐历史数据
UPDATE RESERVATION
   SET end_time = start_time + INTERVAL 2 HOUR
 WHERE end_time IS NULL;

ALTER TABLE RESERVATION
  MODIFY COLUMN end_time DATETIME NOT NULL;

ALTER TABLE RESERVATION
  ADD CONSTRAINT chk_res_range  CHECK (end_time > start_time),
  ADD CONSTRAINT chk_res_status CHECK (status IN ('BOOKED','ARRIVED','CANCELLED','NO_SHOW'));

-- ③ 订单：状态列，按已有的 is_paid 回填
ALTER TABLE ORDERS
  ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'OPEN' COMMENT 'OPEN/PAID/CANCELLED';

UPDATE ORDERS
   SET status = CASE WHEN is_paid THEN 'PAID' ELSE 'OPEN' END;

ALTER TABLE ORDERS
  ADD CONSTRAINT chk_order_status CHECK (status IN ('OPEN','PAID','CANCELLED'));

-- ④ 冲突判定用的索引
CREATE INDEX idx_res_table_start ON RESERVATION (table_id, start_time);

-- ⑤ 触发器改为按 end_time 判断，不再写死 2 小时
DROP TRIGGER IF EXISTS trg_reservation_no_overlap;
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

-- ⑥ 视图同步补 status 列
CREATE OR REPLACE VIEW v_OrderSummary AS
SELECT o.order_id,
       t.table_no,
       o.order_time,
       o.status,
       o.is_paid,
       COUNT(oi.item_id)                                AS item_kinds,
       COALESCE(SUM(oi.quantity * oi.unit_price), 0.00) AS total_amount
FROM   ORDERS o
JOIN   DINING_TABLE t ON t.table_id = o.table_id
LEFT JOIN ORDER_ITEM oi ON oi.order_id = o.order_id
GROUP  BY o.order_id, t.table_no, o.order_time, o.status, o.is_paid;
