package com.campus.marketplace.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

@Mapper
public interface StatsMapper {

    /** R1 各分类成交均价与成交量 */
    @Select("""
        SELECT c.category_id AS categoryId, c.name AS categoryName,
               COUNT(o.order_id) AS dealCount,
               ROUND(AVG(o.deal_price), 2) AS avgDealPrice,
               MIN(o.deal_price) AS minPrice,
               MAX(o.deal_price) AS maxPrice,
               SUM(o.deal_price) AS totalAmount
        FROM trade_order o
        JOIN product p ON p.product_id = o.product_id
        JOIN product_category c ON c.category_id = p.category_id
        WHERE o.status = 'completed'
        GROUP BY c.category_id, c.name
        ORDER BY dealCount DESC
        """)
    List<Map<String, Object>> categoryStats();

    /** R2 低信用活跃卖家 */
    @Select("""
        SELECT u.user_id AS userId, u.nickname AS nickname, u.credit_score AS creditScore,
               (SELECT COUNT(*) FROM product p
                 WHERE p.seller_id = u.user_id
                   AND p.is_deleted = 0
                   AND p.status = 'on_sale') AS onSaleCount,
               COUNT(DISTINCT o.order_id) AS dealCount90d
        FROM sys_user u
        JOIN trade_order o ON o.seller_id = u.user_id
             AND o.status = 'completed'
             AND o.completed_at >= DATE_SUB(NOW(), INTERVAL 90 DAY)
        WHERE u.credit_score < #{threshold} AND u.role = 'user'
        GROUP BY u.user_id, u.nickname, u.credit_score
        ORDER BY u.credit_score ASC
        """)
    List<Map<String, Object>> lowCreditSellers(@Param("threshold") int threshold);

    /** R3 卖家综合排行 */
    @Select("""
        SELECT u.nickname AS sellerName, u.credit_score AS creditScore,
               o.deal_count AS dealCount, o.total_amount AS totalAmount,
               r.avg_rating AS avgRating, r.review_count AS reviewCount
        FROM sys_user u
        JOIN (SELECT seller_id, COUNT(*) AS deal_count, SUM(deal_price) AS total_amount
                FROM trade_order WHERE status = 'completed'
               GROUP BY seller_id) o ON o.seller_id = u.user_id
        LEFT JOIN (SELECT reviewee_id, ROUND(AVG(rating), 2) AS avg_rating, COUNT(*) AS review_count
                     FROM review GROUP BY reviewee_id) r ON r.reviewee_id = u.user_id
        ORDER BY o.deal_count DESC, r.avg_rating DESC
        """)
    List<Map<String, Object>> sellerRanking();

    /** R4 超阈值举报治理列表 */
    @Select("""
        SELECT rr.target_type AS targetType,
               COALESCE(p.title, u2.nickname) AS targetName,
               COUNT(*) AS reportCount,
               SUM(rr.status = 'resolved') AS validCount
        FROM report_record rr
        LEFT JOIN product p ON rr.target_type = 'product' AND p.product_id = rr.target_product_id
        LEFT JOIN sys_user u2 ON rr.target_type = 'user' AND u2.user_id = rr.target_user_id
        WHERE rr.status IN ('pending', 'processing', 'resolved')
        GROUP BY rr.target_type, rr.target_product_id, rr.target_user_id
        HAVING reportCount >= #{threshold}
        ORDER BY reportCount DESC
        """)
    List<Map<String, Object>> reportsOverThreshold(@Param("threshold") int threshold);

    /** R5 月度交易趋势 */
    @Select("""
        SELECT DATE_FORMAT(completed_at, '%Y-%m') AS month,
               COUNT(*) AS dealCount,
               SUM(deal_price) AS totalAmount,
               ROUND(AVG(deal_price), 2) AS avgPrice
        FROM trade_order WHERE status = 'completed'
        GROUP BY month ORDER BY month
        """)
    List<Map<String, Object>> monthlyTrend();
}
