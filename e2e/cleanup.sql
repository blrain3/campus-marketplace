-- 清理 E2E 产生的测试数据（只删 flow.mjs 造的数据：用户名 sel/buy+6位时间戳，商品标题前缀）
-- 说明：MySQL 不允许在一条语句里两次引用同一张临时表，故用普通表 + JOIN 删除，最后 DROP。
USE campus_marketplace;

DROP TABLE IF EXISTS tmp_e2e_users;
DROP TABLE IF EXISTS tmp_e2e_products;
CREATE TABLE tmp_e2e_users (user_id BIGINT PRIMARY KEY);
CREATE TABLE tmp_e2e_products (product_id BIGINT PRIMARY KEY);

INSERT INTO tmp_e2e_users SELECT user_id FROM sys_user WHERE username REGEXP '^(sel|buy)[0-9]{6}b?$';
INSERT INTO tmp_e2e_products SELECT product_id FROM product WHERE title LIKE '端到端测试商品 %';

DELETE r FROM review r JOIN tmp_e2e_users u ON r.reviewer_id = u.user_id;
DELETE r FROM review r JOIN tmp_e2e_users u ON r.reviewee_id = u.user_id;
DELETE r FROM review r JOIN tmp_e2e_products p ON r.product_id = p.product_id;

DELETE o FROM trade_order o JOIN tmp_e2e_users u ON o.buyer_id = u.user_id;
DELETE o FROM trade_order o JOIN tmp_e2e_users u ON o.seller_id = u.user_id;
DELETE o FROM trade_order o JOIN tmp_e2e_products p ON o.product_id = p.product_id;

DELETE rr FROM report_record rr JOIN tmp_e2e_users u ON rr.reporter_id = u.user_id;
DELETE rr FROM report_record rr JOIN tmp_e2e_users u ON rr.target_user_id = u.user_id;
DELETE rr FROM report_record rr JOIN tmp_e2e_products p ON rr.target_product_id = p.product_id;

DELETE cl FROM credit_log cl JOIN tmp_e2e_users u ON cl.user_id = u.user_id;
DELETE f FROM favorite f JOIN tmp_e2e_users u ON f.user_id = u.user_id;
DELETE f FROM favorite f JOIN tmp_e2e_products p ON f.product_id = p.product_id;
DELETE pi FROM product_image pi JOIN tmp_e2e_products p ON pi.product_id = p.product_id;
DELETE p FROM product p JOIN tmp_e2e_products tp ON p.product_id = tp.product_id;
DELETE su FROM sys_user su JOIN tmp_e2e_users u ON su.user_id = u.user_id;

SELECT (SELECT COUNT(*) FROM sys_user WHERE username REGEXP '^(sel|buy)[0-9]{6}b?$') AS left_users,
       (SELECT COUNT(*) FROM product WHERE title LIKE '端到端测试商品 %') AS left_products;

DROP TABLE IF EXISTS tmp_e2e_users;
DROP TABLE IF EXISTS tmp_e2e_products;
