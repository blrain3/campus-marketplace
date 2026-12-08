package com.campus.marketplace.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.marketplace.common.BizException;
import com.campus.marketplace.dto.ReportDto;
import com.campus.marketplace.entity.Product;
import com.campus.marketplace.entity.ReportRecord;
import com.campus.marketplace.entity.SysUser;
import com.campus.marketplace.mapper.ProductMapper;
import com.campus.marketplace.mapper.ReportRecordMapper;
import com.campus.marketplace.mapper.StatsMapper;
import com.campus.marketplace.mapper.SysUserMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportService {

    private final ReportRecordMapper reportMapper;
    private final ProductMapper productMapper;
    private final SysUserMapper userMapper;
    private final StatsMapper statsMapper;
    private final JdbcTemplate jdbc;

    public ReportService(ReportRecordMapper reportMapper, ProductMapper productMapper,
                         SysUserMapper userMapper, StatsMapper statsMapper, JdbcTemplate jdbc) {
        this.reportMapper = reportMapper;
        this.productMapper = productMapper;
        this.userMapper = userMapper;
        this.statsMapper = statsMapper;
        this.jdbc = jdbc;
    }

    public Map<String, Object> create(Long reporterId, ReportDto.CreateReq req) {
        ReportRecord r = new ReportRecord();
        r.setReporterId(reporterId);
        r.setTargetType(req.targetType());
        r.setReasonType(req.reasonType());
        r.setReasonDetail(req.reasonDetail());
        r.setStatus("pending");
        if ("product".equals(req.targetType())) {
            if (req.targetProductId() == null) throw BizException.of("举报商品时 targetProductId 必填");
            Product p = productMapper.selectById(req.targetProductId());
            if (p == null) throw BizException.notFound("被举报商品不存在");
            if (p.getSellerId().equals(reporterId)) throw BizException.of("不能举报自己的商品");
            r.setTargetProductId(req.targetProductId());
            r.setTargetUserId(null);
        } else if ("user".equals(req.targetType())) {
            if (req.targetUserId() == null) throw BizException.of("举报用户时 targetUserId 必填");
            if (req.targetUserId().equals(reporterId)) throw BizException.of("不能举报自己");
            if (userMapper.selectById(req.targetUserId()) == null) throw BizException.notFound("被举报用户不存在");
            r.setTargetUserId(req.targetUserId());
            r.setTargetProductId(null);
        } else {
            throw BizException.of("targetType 只能是 product 或 user");
        }
        reportMapper.insert(r);
        return Map.of("reportId", r.getReportId(), "status", r.getStatus());
    }

    public List<Map<String, Object>> mine(Long userId) {
        return reportMapper.selectList(new LambdaQueryWrapper<ReportRecord>()
                        .eq(ReportRecord::getReporterId, userId).orderByDesc(ReportRecord::getCreatedAt))
                .stream().map(r -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("reportId", r.getReportId());
                    m.put("targetType", r.getTargetType());
                    m.put("targetProductId", r.getTargetProductId());
                    m.put("targetUserId", r.getTargetUserId());
                    m.put("reasonType", r.getReasonType());
                    m.put("status", r.getStatus());
                    m.put("handleResult", r.getHandleResult());
                    m.put("createdAt", r.getCreatedAt());
                    m.put("handledAt", r.getHandledAt());
                    return m;
                }).toList();
    }

    public List<Map<String, Object>> overThreshold(int threshold) {
        return statsMapper.reportsOverThreshold(threshold);
    }

    /** 管理员处理举报：调用 sp_handle_report（内部完成状态更新、下架/冻结、扣分与写流水） */
    public void handle(Long handlerId, Long reportId, ReportDto.HandleReq req) {
        try {
            jdbc.update("CALL sp_handle_report(?, ?, ?, ?)", reportId, handlerId,
                    Boolean.TRUE.equals(req.valid()) ? 1 : 0,
                    req.result() == null ? "" : req.result());
        } catch (Exception e) {
            throw BizException.of("处理失败：" + e.getMessage());
        }
    }

    @Transactional
    public void freeze(Long adminId, Long userId, boolean freeze) {
        SysUser u = userMapper.selectById(userId);
        if (u == null) throw BizException.notFound("用户不存在");
        if ("admin".equals(u.getRole())) throw BizException.of("不能冻结管理员账号");
        SysUser patch = new SysUser();
        patch.setUserId(userId);
        patch.setStatus(freeze ? "frozen" : "active");
        userMapper.updateById(patch);
    }
}
