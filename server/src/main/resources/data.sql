  USE campus_marketplace;
  -- 用户：除小明（user_id=5，初始 78，用于验证 R2
  INSERT INTO sys_user(user_id, username, password_hash, nickname,
  student_no, credit_score, status, role) VALUES
  (1,'zhangsan','{bcrypt}demo','张三','20230001',100,'active','user'),
  (2,'lisi','{bcrypt}demo','李四','20230002',100,'active','user'),
  (3,'wangwu','{bcrypt}demo','王五','20230003',100,'active','user'),
  (4,'zhaoliu','{bcrypt}demo','赵六','20230004',100,'active','user'),
  (5,'xiaoming','{bcrypt}demo','小明','20230005',78,'active','user'),
  (6,'admin','{bcrypt}demo','管理员',NULL,100,'active','admin');
  INSERT INTO product_category(category_id, parent_id, name) VALUES
  (1,NULL,'教材书籍'),(2,NULL,'电子产品'),(3,NULL,'生活用品'),
  (4,NULL,'体育用品'),(5,1,'专业教材'),(6,1,'考研资料'),
  (7,2,'手机数码'),(8,2,'电脑配件');
  INSERT INTO product(product_id, seller_id, category_id, title,
  description, price, original_price, condition_level, status,
  is_deleted, published_at) VALUES
  (1,1,5,'高等数学教材 同济版
  上册','高等数学教材，九成新，无笔记，适合大一复习使用。',25.00,59.00,'good','sold',0,NOW()),
  (2,1,6,'考研英语真题集','考研英语历年真题，含解析。',30.00,68.00,'like_new','on_sale',0,NOW()),
  (3,2,7,'二手平板电脑
  64G','平板电脑，电池良好，适合看网课记笔记。',899.00,2199.00,'good','on_sale',0,NOW()),
  (4,3,8,'机械键盘
  青轴','机械键盘，手感清脆，宿舍使用注意音量。',120.00,299.00,'good','reserved',0,NOW()),
  (5,4,3,'宿舍小冰箱','小冰箱，制冷正常，毕业出。',150.00,399.00,'fair','on_sale',0,NOW()),
  (6,5,4,'羽毛球拍','羽毛球拍，刚换线。',60.00,159.00,'good','sold',0,NOW()),
  (7,2,5,'数据结构教材','数据结构教材，少量划线。',20.00,49.00,'fair','on_sale',0,NOW()),
  (8,3,3,'台灯
  护眼','护眼台灯，三档调光。',35.00,89.00,'like_new','on_sale',1,NOW()),
  (9,5,7,'山寨手机
  低价出','描述与实物不符的示例违规商品，用于举报演示。',199.00,999.00,'old','off_shelf',0,NOW()),
  (10,4,6,'线性代数辅导书','线性代数辅导与习题全解。',18.00,42.00,'good','on_sale',0,NOW());
  -- 订单：覆盖 pending / confirmed / completed / cancelled
  INSERT INTO trade_order(order_id, order_no, product_id, buyer_id,
  seller_id, deal_price, status, confirmed_at, completed_at) VALUES
  (1,'SO202611010001',1,2,1,25.00,'completed',NOW(),NOW()),
  (2,'SO202611020001',4,1,3,120.00,'confirmed',NOW(),NULL),
  (3,'SO202611030001',3,4,2,899.00,'pending',NULL,NULL),
  (4,'SO202611040001',6,3,5,60.00,'completed',NOW(),NOW()),
  (5,'SO202611050001',2,3,1,30.00,'cancelled',NULL,NULL);
  -- 评价：插入后触发器自动调整被评价人信用分并写 credit_log
  INSERT INTO review(order_id, reviewer_id, reviewee_id, product_id,
  rating, content) VALUES
  (1,2,1,1,5,'教材很新，卖家发货快。'),
  (1,1,2,1,4,'买家沟通顺畅，准时见面。'),
  (4,3,5,6,1,'商品与描述不符，体验差。');
  -- 举报：商品 9 被举报 3 次，达到治理阈值
  INSERT INTO report_record(reporter_id, target_type,
  target_product_id, target_user_id, reason_type, reason_detail,
  status) VALUES
  (1,'product',9,NULL,'fake','疑似虚假宣传','pending'),
  (2,'product',9,NULL,'fraud','要求先付款，疑似诈骗','pending'),
  (3,'product',9,NULL,'fake','图片与价格明显不符','processing'),
  (4,'user',NULL,5,'abuse','交易中辱骂买家','pending');
