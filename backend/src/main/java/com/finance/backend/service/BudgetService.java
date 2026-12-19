package com.finance.backend.service;

import com.finance.backend.dto.BudgetRequest;
import com.finance.backend.entity.Budget;

import java.util.List;
import java.util.Map;

public interface BudgetService {
    List<Budget> list(Long userId, String month);
    Budget getById(Long userId, Long id);
    Budget create(Long userId, BudgetRequest request);
    void update(Long userId, Long id, BudgetRequest request);
    void delete(Long userId, Long id);
    List<Map<String, Object>> progress(Long userId, String month);
}
