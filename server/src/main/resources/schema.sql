  -- A.1 建库与建表
  CREATE DATABASE IF NOT EXISTS campus_marketplace
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
  USE campus_marketplace;
  CREATE TABLE sys_user (
  user_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(50) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  nickname VARCHAR(50) NOT NULL,
  avatar_url VARCHAR(255) NULL,
  phone VARCHAR(20) NULL,
  email VARCHAR(100) NULL,
  student_no VARCHAR(30) NULL,
  credit_score INT NOT NULL DEFAULT 100,
  status VARCHAR(20) NOT NULL DEFAULT 'active',
  role VARCHAR(20) NOT NULL DEFAULT 'user',
  last_login_at DATETIME NULL,
  is_deleted TINYINT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
  ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_user_username (username),
  UNIQUE KEY uk_user_student_no (student_no),
  UNIQUE KEY uk_user_phone (phone),
  CONSTRAINT chk_user_credit CHECK (credit_score BETWEEN 0 AND 120),
  CONSTRAINT chk_user_status CHECK (status IN ('active','frozen')),
  CONSTRAINT chk_user_role CHECK (role IN ('user','admin'))
  ) ENGINE = InnoDB;
  CREATE TABLE product_category (
  category_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  parent_id BIGINT NULL,
  name VARCHAR(50) NOT NULL,
  icon VARCHAR(255) NULL,
  sort_order INT NOT NULL DEFAULT 0,
  status VARCHAR(20) NOT NULL DEFAULT 'active',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
  ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_category_parent (parent_id),
  CONSTRAINT fk_category_parent FOREIGN KEY (parent_id)
  REFERENCES product_category(category_id),
  CONSTRAINT chk_category_status CHECK (status IN ('active','disabled'))
  ) ENGINE = InnoDB;
  CREATE TABLE product (
  product_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  seller_id BIGINT NOT NULL,
  category_id BIGINT NOT NULL,
  title VARCHAR(100) NOT NULL,
  description TEXT NULL,
  price DECIMAL(10,2) NOT NULL,
  original_price DECIMAL(10,2) NULL,
  condition_level VARCHAR(20) NOT NULL DEFAULT 'good',
  status VARCHAR(20) NOT NULL DEFAULT 'on_sale',
  view_count INT NOT NULL DEFAULT 0,
  is_deleted TINYINT NOT NULL DEFAULT 0,
  published_at DATETIME NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
  ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_product_list (category_id, status, is_deleted, published_at),
  KEY idx_product_seller (seller_id, status),
  FULLTEXT KEY ft_product_title_desc (title, description) WITH PARSER
  ngram,
  CONSTRAINT fk_product_seller FOREIGN KEY (seller_id)
  REFERENCES sys_user(user_id),
  CONSTRAINT fk_product_category FOREIGN KEY (category_id)
  REFERENCES product_category(category_id),
  CONSTRAINT chk_product_price CHECK (price > 0),
  CONSTRAINT chk_product_status CHECK
  (status IN ('on_sale','reserved','sold','off_shelf')),
  CONSTRAINT chk_product_condition CHECK
  (condition_level IN ('brand_new','like_new','good','fair','old'))
  ) ENGINE = InnoDB;
  CREATE TABLE product_image (
  image_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  product_id BIGINT NOT NULL,
  image_url VARCHAR(255) NOT NULL,
  sort_order INT NOT NULL DEFAULT 0,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_image_product (product_id),
  CONSTRAINT fk_image_product FOREIGN KEY (product_id)
  REFERENCES product(product_id) ON DELETE CASCADE
  ) ENGINE = InnoDB;
  CREATE TABLE favorite (
  favorite_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_favorite_user_product (user_id, product_id),
  CONSTRAINT fk_fav_user FOREIGN KEY (user_id) REFERENCES
  sys_user(user_id),
  CONSTRAINT fk_fav_product FOREIGN KEY (product_id) REFERENCES
  product(product_id)
  ) ENGINE = InnoDB;
  CREATE TABLE trade_order (
  order_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_no VARCHAR(32) NOT NULL,
  product_id BIGINT NOT NULL,
  buyer_id BIGINT NOT NULL,
  seller_id BIGINT NOT NULL,
  deal_price DECIMAL(10,2) NOT NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'pending',
  remark VARCHAR(500) NULL,
  active_product_id BIGINT GENERATED ALWAYS AS (
  CASE WHEN status IN ('confirmed','completed')
  THEN product_id ELSE NULL END) STORED,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  confirmed_at DATETIME NULL,
  completed_at DATETIME NULL,
  closed_at DATETIME NULL,
  UNIQUE KEY uk_order_no (order_no),
  UNIQUE KEY uk_order_active_product (active_product_id),
  KEY idx_order_buyer (buyer_id, status),
  KEY idx_order_seller (seller_id, status),
  KEY idx_order_product (product_id, status),
  CONSTRAINT fk_order_product FOREIGN KEY (product_id)
  REFERENCES product(product_id),
  CONSTRAINT fk_order_buyer FOREIGN KEY (buyer_id)
  REFERENCES sys_user(user_id),
  CONSTRAINT fk_order_seller FOREIGN KEY (seller_id)
  REFERENCES sys_user(user_id),
  CONSTRAINT chk_order_status CHECK
  (status IN
  ('pending','confirmed','completed','rejected','cancelled')),
  CONSTRAINT chk_order_buyer_seller CHECK (buyer_id <> seller_id)
  ) ENGINE = InnoDB;
  CREATE TABLE review (
  review_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  order_id BIGINT NOT NULL,
  reviewer_id BIGINT NOT NULL,
  reviewee_id BIGINT NOT NULL,
  product_id BIGINT NOT NULL,
  rating INT NOT NULL,
  content VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  -- 同一订单同一评价人仅能评价一次（支持买卖双方各评一次）
  UNIQUE KEY uk_review_order_reviewer (order_id, reviewer_id),
  -- 备选：若要求一笔订单全局仅一条评价，改用下一行并删除上一行
  -- UNIQUE KEY uk_review_order (order_id),
  KEY idx_review_reviewee (reviewee_id, created_at),
  CONSTRAINT fk_review_order FOREIGN KEY (order_id)
  REFERENCES trade_order(order_id),
  CONSTRAINT fk_review_reviewer FOREIGN KEY (reviewer_id)
  REFERENCES sys_user(user_id),
  CONSTRAINT fk_review_reviewee FOREIGN KEY (reviewee_id)
  REFERENCES sys_user(user_id),
  CONSTRAINT fk_review_product FOREIGN KEY (product_id)
  REFERENCES product(product_id),
  CONSTRAINT chk_review_rating CHECK (rating BETWEEN 1 AND 5)
  ) ENGINE = InnoDB;
  CREATE TABLE report_record (
  report_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  reporter_id BIGINT NOT NULL,
  target_type VARCHAR(20) NOT NULL,
  target_product_id BIGINT NULL,
  target_user_id BIGINT NULL,
  reason_type VARCHAR(30) NOT NULL,
  reason_detail VARCHAR(500) NULL,
  status VARCHAR(20) NOT NULL DEFAULT 'pending',
  handler_id BIGINT NULL,
  handle_result VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  handled_at DATETIME NULL,
  KEY idx_report_target_product (target_type, target_product_id,
  status),
  KEY idx_report_target_user (target_type, target_user_id, status),
  KEY idx_report_reporter (reporter_id, created_at),
  CONSTRAINT fk_report_reporter FOREIGN KEY (reporter_id)
  REFERENCES sys_user(user_id),
  CONSTRAINT fk_report_product FOREIGN KEY (target_product_id)
  REFERENCES product(product_id),
  CONSTRAINT fk_report_tuser FOREIGN KEY (target_user_id)
  REFERENCES sys_user(user_id),
  CONSTRAINT fk_report_handler FOREIGN KEY (handler_id)
  REFERENCES sys_user(user_id),
  CONSTRAINT chk_report_target CHECK (
  (target_type = 'product' AND target_product_id IS NOT NULL
  AND target_user_id IS NULL)
  OR (target_type = 'user' AND target_user_id IS NOT NULL
  AND target_product_id IS NULL)),
  CONSTRAINT chk_report_status CHECK
  (status IN ('pending','processing','resolved','rejected'))
  ) ENGINE = InnoDB;
  CREATE TABLE credit_log (
  log_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  change_value INT NOT NULL,
  before_score INT NOT NULL,
  after_score INT NOT NULL,
  source_type VARCHAR(30) NOT NULL,
  source_id BIGINT NULL,
  remark VARCHAR(500) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_credit_user_time (user_id, created_at),
  CONSTRAINT fk_credit_user FOREIGN KEY (user_id)
  REFERENCES sys_user(user_id),
  CONSTRAINT chk_credit_source CHECK
  (source_type IN ('review','report_penalty','admin_adjust'))
  ) ENGINE = InnoDB;
  -- A.2 触发器、视图与存储过程
  DELIMITER $$
  CREATE TRIGGER trg_review_after_insert
  AFTER INSERT ON review FOR EACH ROW
  BEGIN
  DECLARE v_delta INT DEFAULT 0;
  DECLARE v_before INT; DECLARE v_after INT;
  SET v_delta = CASE NEW.rating WHEN 5 THEN 2 WHEN 4 THEN 1
  WHEN 3 THEN 0 WHEN 2 THEN -2 ELSE -5 END;
  SELECT credit_score INTO v_before FROM sys_user
  WHERE user_id = NEW.reviewee_id;
  SET v_after = LEAST(120, GREATEST(0, v_before + v_delta));
  UPDATE sys_user SET credit_score = v_after
  WHERE user_id = NEW.reviewee_id;
  INSERT INTO credit_log(user_id, change_value, before_score,
  after_score, source_type, source_id, remark)
  VALUES (NEW.reviewee_id, v_after - v_before, v_before, v_after,
  'review', NEW.review_id,
  CONCAT('订单评价，评分 ', NEW.rating, ' 星'));
  END$$
  CREATE TRIGGER trg_order_after_update
  AFTER UPDATE ON trade_order FOR EACH ROW
  BEGIN
  -- 注：MySQL 不允许在 trade_order 的触发器内再修改 trade_order 本表，
  -- 故同商品其余 pending 请求的关闭由应用层在同一事务中完成（见 7.2
  IF NEW.status = 'completed' AND OLD.status <> 'completed' THEN
  UPDATE product SET status = 'sold' WHERE product_id = NEW.product_id;
  ELSEIF NEW.status = 'confirmed' AND OLD.status = 'pending' THEN
  UPDATE product SET status = 'reserved'
  WHERE product_id = NEW.product_id;
  ELSEIF NEW.status = 'cancelled' AND OLD.status = 'confirmed' THEN
  UPDATE product SET status = 'on_sale'
  WHERE product_id = NEW.product_id AND status = 'reserved';
  END IF;
  END$$
  DELIMITER ;
  CREATE VIEW v_product_list AS
  SELECT p.product_id, p.title, p.price, p.original_price,
  p.condition_level, p.status, p.view_count, p.published_at,
  c.name AS category_name, u.nickname AS seller_name,
  u.credit_score AS seller_credit
  FROM product p
  JOIN product_category c ON c.category_id = p.category_id
  JOIN sys_user u ON u.user_id = p.seller_id
  WHERE p.is_deleted = 0;
  CREATE VIEW v_category_trade_stats AS
  SELECT c.category_id, c.name AS category_name,
  COUNT(o.order_id) AS deal_count,
  ROUND(AVG(o.deal_price), 2) AS avg_deal_price,
  SUM(o.deal_price) AS total_amount
  FROM product_category c
  LEFT JOIN product p ON p.category_id = c.category_id
  LEFT JOIN trade_order o ON o.product_id = p.product_id
  AND o.status = 'completed'
  GROUP BY c.category_id, c.name;
  DELIMITER $$
  CREATE PROCEDURE sp_confirm_order(IN p_order_id BIGINT,
  IN p_seller_id BIGINT)
  BEGIN
  DECLARE v_status VARCHAR(20);
  START TRANSACTION;
  SELECT status INTO v_status FROM trade_order
  WHERE order_id = p_order_id AND seller_id = p_seller_id
  FOR UPDATE;
  IF v_status IS NULL THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '订单不存在或无权操作';
  ELSEIF v_status <> 'pending' THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '订单状态不允许确认';
  END IF;
  -- 若同商品已有有效成交，此处将触发 uk_order_active_product 冲突并回滚
  UPDATE trade_order SET status = 'confirmed', confirmed_at = NOW()
  WHERE order_id = p_order_id;
  COMMIT;
  END$$
  CREATE PROCEDURE sp_handle_report(IN p_report_id BIGINT,
  IN p_handler_id BIGINT, IN p_valid TINYINT, IN p_result VARCHAR(500))
  BEGIN
  DECLARE v_type VARCHAR(20);
  DECLARE v_pid BIGINT; DECLARE v_uid BIGINT;
  DECLARE v_before INT; DECLARE v_after INT;
  DECLARE v_user BIGINT DEFAULT NULL;
  START TRANSACTION;
  SELECT target_type, target_product_id, target_user_id
  INTO v_type, v_pid, v_uid FROM report_record
  WHERE report_id = p_report_id FOR UPDATE;
  UPDATE report_record
  SET status = IF(p_valid = 1, 'resolved', 'rejected'),
  handler_id = p_handler_id, handle_result = p_result,
  handled_at = NOW()
  WHERE report_id = p_report_id;
  IF p_valid = 1 AND v_type = 'product' THEN
  UPDATE product SET status = 'off_shelf' WHERE product_id = v_pid;
  SELECT seller_id INTO v_user FROM product WHERE product_id = v_pid;
  ELSEIF p_valid = 1 AND v_type = 'user' THEN
  UPDATE sys_user SET status = 'frozen' WHERE user_id = v_uid;
  SET v_user = v_uid;
  END IF;
  -- 举报成立：被举报方扣 5 分并写信用流水（下限 0）
  IF p_valid = 1 AND v_user IS NOT NULL THEN
  SELECT credit_score INTO v_before FROM sys_user WHERE user_id = v_user
  FOR UPDATE;
  SET v_after = GREATEST(0, v_before - 5);
  UPDATE sys_user SET credit_score = v_after WHERE user_id = v_user;
  INSERT INTO credit_log(user_id, change_value, before_score,
  after_score,
  source_type, source_id, remark)
  VALUES (v_user, v_after - v_before, v_before, v_after,
  'report_penalty', p_report_id,
  CONCAT('举报成立扣分，举报单号 ', p_report_id));
  END IF;
  COMMIT;
  END$$
  DELIMITER ;
