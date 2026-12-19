package com.finance.backend.service;

import java.util.Map;

public interface StatisticsService {
    Map<String, Object> summary(Long userId, String month);
    Map<String, Object> trend(Long userId, int months);
    java.util.List<Map<String, Object>> categories(Long userId, String month, int type);
}
