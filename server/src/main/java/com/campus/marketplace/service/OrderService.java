package com.campus.marketplace.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.marketplace.common.BizException;
import com.campus.marketplace.dto.OrderDto;
import com.campus.marketplace.entity.Product;
import com.campus.marketplace.entity.SysUser;
import com.campus.marketplace.entity.TradeOrder;
import com.campus.marketplace.mapper.ProductMapper;
import com.campus.marketplace.mapper.SysUserMapper;
import com.campus.marketplace.mapper.TradeOrderMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class OrderService {

    private final TradeOrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final SysUserMapper userMapper;
    private final JdbcTemplate jdbc;

    public OrderService(TradeOrderMapper orderMapper, ProductMapper productMapper,
                        SysUserMapper userMapper, JdbcTemplate jdbc) {
        this.orderMapper = orderMapper;
        this.productMapper = productMapper;
        this.userMapper = userMapper;
        this.jdbc = jdbc;
    }

    @Transactional
    public Map<String, Object> create(Long buyerId, OrderDto.CreateReq req) {
        Product p = productMapper.selectById(req.productId());
        if (p == null || p.getIsDeleted() == 1) throw BizException.notFound("商品不存在或已删除");
        if (!"on_sale".equals(p.getStatus())) throw BizException.of("商品当前不可购买：" + p.getStatus());
        if (p.getSellerId().equals(buyerId)) throw BizException.of("不能购买自己发布的商品");
        SysUser buyer = userMapper.selectById(buyerId);
        if (buyer == null || "frozen".equals(buyer.getStatus())) throw BizException.forbidden("账号状态异常，无法下单");

        TradeOrder o = new TradeOrder();
        o.setOrderNo(nextOrderNo());
        o.setProductId(p.getProductId());
        o.setBuyerId(buyerId);
        o.setSellerId(p.getSellerId());
        o.setDealPrice(p.getPrice());
        o.setStatus("pending");
        o.setRemark(req.remark());
        orderMapper.insert(o);
        return toVo(orderMapper.selectById(o.getOrderId()));
    }

    public List<Map<String, Object>> buying(Long userId) {
        return orderMapper.selectList(new LambdaQueryWrapper<TradeOrder>()
                        .eq(TradeOrder::getBuyerId, userId).orderByDesc(TradeOrder::getCreatedAt))
                .stream().map(this::toVo).toList();
    }

    public List<Map<String, Object>> selling(Long userId) {
        return orderMapper.selectList(new LambdaQueryWrapper<TradeOrder>()
                        .eq(TradeOrder::getSellerId, userId).orderByDesc(TradeOrder::getCreatedAt))
                .stream().map(this::toVo).toList();
    }

    /** 卖家确认：调用存储过程 sp_confirm_order，唯一约束冲突由全局异常处理转 409 */
    public void confirm(Long sellerId, Long orderId) {
        try {
            jdbc.update("CALL sp_confirm_order(?, ?)", orderId, sellerId);
        } catch (DuplicateKeyException e) {
            throw BizException.conflict("该商品已被其他买家确认购买");
        } catch (Exception e) {
            String msg = String.valueOf(e.getMessage()) + " " + (e.getCause() == null ? "" : e.getCause().getMessage());
            if (msg.contains("uk_order_active_product") || msg.contains("Duplicate entry")) {
                throw BizException.conflict("该商品已被其他买家确认购买");
            }
            if (msg.contains("订单不存在或无权操作")) throw BizException.notFound("订单不存在或无权操作");
            if (msg.contains("订单状态不允许确认")) throw BizException.of("订单状态不允许确认");
            throw BizException.of("确认订单失败：" + msg);
        }
    }

    @Transactional
    public void reject(Long sellerId, Long orderId) {
        TradeOrder o = requireSeller(sellerId, orderId);
        if (!"pending".equals(o.getStatus())) throw BizException.of("只有待确认订单可以拒绝");
        TradeOrder patch = new TradeOrder();
        patch.setOrderId(orderId);
        patch.setStatus("rejected");
        patch.setClosedAt(LocalDateTime.now());
        orderMapper.updateById(patch);
    }

    @Transactional
    public void complete(Long userId, Long orderId, String remark) {
        TradeOrder o = orderMapper.selectById(orderId);
        if (o == null) throw BizException.notFound("订单不存在");
        if (!o.getBuyerId().equals(userId) && !o.getSellerId().equals(userId))
            throw BizException.forbidden("无权操作该订单");
        if (!"confirmed".equals(o.getStatus())) throw BizException.of("只有已确认订单可以确认完成");
        TradeOrder patch = new TradeOrder();
        patch.setOrderId(orderId);
        patch.setStatus("completed");
        patch.setCompletedAt(LocalDateTime.now());
        if (remark != null && !remark.isBlank()) patch.setRemark(remark);
        orderMapper.updateById(patch);
        // 商品置为已售出，并关闭其余待确认请求
        jdbc.update("UPDATE trade_order SET status='cancelled', closed_at=NOW(), remark='商品已售出' "
                + "WHERE product_id=? AND status='pending' AND order_id<>?", o.getProductId(), orderId);
    }

    @Transactional
    public void cancel(Long buyerId, Long orderId) {
        TradeOrder o = orderMapper.selectById(orderId);
        if (o == null) throw BizException.notFound("订单不存在");
        if (!o.getBuyerId().equals(buyerId)) throw BizException.forbidden("只有买家可以取消订单");
        if (!List.of("pending", "confirmed").contains(o.getStatus()))
            throw BizException.of("当前状态不可取消：" + o.getStatus());
        TradeOrder patch = new TradeOrder();
        patch.setOrderId(orderId);
        patch.setStatus("cancelled");
        patch.setClosedAt(LocalDateTime.now());
        orderMapper.updateById(patch);
    }

    private TradeOrder requireSeller(Long sellerId, Long orderId) {
        TradeOrder o = orderMapper.selectById(orderId);
        if (o == null) throw BizException.notFound("订单不存在");
        if (!o.getSellerId().equals(sellerId)) throw BizException.forbidden("只有卖家可以操作该订单");
        return o;
    }

    private String nextOrderNo() {
        String day = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        Integer seq = jdbc.queryForObject(
                "SELECT COUNT(*) FROM trade_order WHERE order_no LIKE ?", Integer.class, "SO" + day + "%");
        return "SO" + day + String.format("%04d", (seq == null ? 0 : seq) + 1);
    }

    private Map<String, Object> toVo(TradeOrder o) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("orderId", o.getOrderId());
        m.put("orderNo", o.getOrderNo());
        m.put("productId", o.getProductId());
        m.put("buyerId", o.getBuyerId());
        m.put("sellerId", o.getSellerId());
        m.put("dealPrice", o.getDealPrice());
        m.put("status", o.getStatus());
        m.put("remark", o.getRemark());
        m.put("createdAt", o.getCreatedAt());
        m.put("confirmedAt", o.getConfirmedAt());
        m.put("completedAt", o.getCompletedAt());
        Product p = productMapper.selectById(o.getProductId());
        m.put("productTitle", p == null ? null : p.getTitle());
        return m;
    }
}
