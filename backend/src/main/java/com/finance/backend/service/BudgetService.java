package com.finance.backend.service;

import com.finance.backend.dto.BudgetRequest;
import com.finance.backend.vo.BudgetCurrentVO;
import com.finance.backend.vo.BudgetVO;

import java.util.List;

public interface BudgetService {

    /** 设置/更新月度预算（同用户+月份+分类唯一，categoryId 为空表示总预算） */
    Long setBudget(Long userId, BudgetRequest request);

    /** 获取指定月份预算进度（默认当前月） */
    BudgetCurrentVO getCurrent(Long userId, String month);

    /** 当前用户预算列表，month 可选 */
    List<BudgetVO> listBudgets(Long userId, String month);
}