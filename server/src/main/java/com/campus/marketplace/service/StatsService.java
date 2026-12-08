package com.campus.marketplace.service;

import com.campus.marketplace.mapper.StatsMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Service
public class StatsService {

    private final StatsMapper statsMapper;

    public StatsService(StatsMapper statsMapper) { this.statsMapper = statsMapper; }

    public List<Map<String, Object>> category() { return statsMapper.categoryStats(); }
    public List<Map<String, Object>> lowCreditSellers(int threshold) { return statsMapper.lowCreditSellers(threshold); }
    public List<Map<String, Object>> sellerRanking() { return statsMapper.sellerRanking(); }
    public List<Map<String, Object>> monthly() { return statsMapper.monthlyTrend(); }
}
