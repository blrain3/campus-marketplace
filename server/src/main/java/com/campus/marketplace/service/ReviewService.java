package com.campus.marketplace.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.marketplace.common.BizException;
import com.campus.marketplace.dto.ReviewDto;
import com.campus.marketplace.entity.Review;
import com.campus.marketplace.entity.SysUser;
import com.campus.marketplace.entity.TradeOrder;
import com.campus.marketplace.mapper.ReviewMapper;
import com.campus.marketplace.mapper.SysUserMapper;
import com.campus.marketplace.mapper.TradeOrderMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class ReviewService {

    private final ReviewMapper reviewMapper;
    private final TradeOrderMapper orderMapper;
    private final SysUserMapper userMapper;

    public ReviewService(ReviewMapper reviewMapper, TradeOrderMapper orderMapper, SysUserMapper userMapper) {
        this.reviewMapper = reviewMapper;
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
    }

    public Map<String, Object> create(Long reviewerId, ReviewDto.CreateReq req) {
        TradeOrder o = orderMapper.selectById(req.orderId());
        if (o == null) throw BizException.notFound("订单不存在");
        if (!"completed".equals(o.getStatus())) throw BizException.of("只有已完成订单可以评价");
        Long revieweeId;
        if (o.getBuyerId().equals(reviewerId)) revieweeId = o.getSellerId();
        else if (o.getSellerId().equals(reviewerId)) revieweeId = o.getBuyerId();
        else throw BizException.forbidden("只有订单买卖双方可以评价");

        Review r = new Review();
        r.setOrderId(o.getOrderId());
        r.setReviewerId(reviewerId);
        r.setRevieweeId(revieweeId);
        r.setProductId(o.getProductId());
        r.setRating(req.rating());
        r.setContent(req.content());
        try {
            reviewMapper.insert(r);
        } catch (DuplicateKeyException e) {
            throw BizException.conflict("您已评价过该订单");
        }
        SysUser after = userMapper.selectById(revieweeId);
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("reviewId", r.getReviewId());
        m.put("revieweeId", revieweeId);
        m.put("revieweeCredit", after == null ? null : after.getCreditScore());
        return m;
    }

    public List<Map<String, Object>> received(Long userId) {
        List<Review> list = reviewMapper.selectList(new LambdaQueryWrapper<Review>()
                .eq(Review::getRevieweeId, userId).orderByDesc(Review::getCreatedAt));
        List<Map<String, Object>> out = new ArrayList<>();
        for (Review r : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("reviewId", r.getReviewId());
            m.put("orderId", r.getOrderId());
            m.put("rating", r.getRating());
            m.put("content", r.getContent());
            m.put("createdAt", r.getCreatedAt());
            SysUser reviewer = userMapper.selectById(r.getReviewerId());
            m.put("reviewerName", reviewer == null ? null : reviewer.getNickname());
            out.add(m);
        }
        return out;
    }
}
