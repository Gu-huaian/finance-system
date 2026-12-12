package com.finance.backend.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.finance.backend.common.BusinessException;
import com.finance.backend.common.ResultCode;
import com.finance.backend.dto.BudgetRequest;
import com.finance.backend.entity.Bill;
import com.finance.backend.entity.Budget;
import com.finance.backend.entity.Category;
import com.finance.backend.mapper.BillMapper;
import com.finance.backend.mapper.BudgetMapper;
import com.finance.backend.mapper.CategoryMapper;
import com.finance.backend.service.BudgetService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class BudgetServiceImpl implements BudgetService {

    private static final long SYSTEM_USER_ID = 0L;
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999.99");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final BudgetMapper budgetMapper;
    private final BillMapper billMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public List<Budget> list(Long userId, String month) {
        String selectedMonth = parseMonth(month);
        return budgetMapper.selectList(Wrappers.<Budget>lambdaQuery()
                .eq(Budget::getUserId, userId)
                .eq(Budget::getMonth, selectedMonth)
                .orderByAsc(Budget::getBudgetType, Budget::getCategoryId, Budget::getId));
    }

    @Override
    public Budget getById(Long userId, Long id) {
        return requireBudget(userId, id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Budget create(Long userId, BudgetRequest request) {
        if (request == null || request.getBudgetType() == null
                || (request.getBudgetType() != 1 && request.getBudgetType() != 2)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "预算类型只能为1(总预算)或2(分类预算)");
        }
        BigDecimal amount = request.getAmount();
        validateAmount(amount);
        String month = parseMonth(request.getMonth());
        Long categoryId = request.getBudgetType() == 1 ? null : request.getCategoryId();
        if (request.getBudgetType() == 2) validateCategory(userId, categoryId);
        BigDecimal threshold = request.getWarnThreshold() == null ? new BigDecimal("80.00") : request.getWarnThreshold();
        validateThreshold(threshold);

        var duplicate = Wrappers.<Budget>lambdaQuery().eq(Budget::getUserId, userId)
                .eq(Budget::getMonth, month).eq(Budget::getBudgetType, request.getBudgetType());
        if (categoryId == null) duplicate.isNull(Budget::getCategoryId);
        else duplicate.eq(Budget::getCategoryId, categoryId);
        if (budgetMapper.selectCount(duplicate) > 0) {
            throw new BusinessException(ResultCode.CONFLICT, "该月份已经存在相同预算");
        }

        Budget budget = new Budget();
        budget.setUserId(userId);
        budget.setBudgetType(request.getBudgetType());
        budget.setCategoryId(categoryId);
        budget.setAmount(amount);
        budget.setMonth(month);
        budget.setWarnThreshold(threshold);
        budget.setStatus(1);
        budgetMapper.insert(budget);
        return budget;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void update(Long userId, Long id, BudgetRequest request) {
        Budget budget = requireBudget(userId, id);
        if (request == null) throw new BusinessException(ResultCode.BAD_REQUEST, "请求体不能为空");
        Budget update = new Budget();
        update.setId(id);
        if (request.getAmount() != null) {
            validateAmount(request.getAmount());
            update.setAmount(request.getAmount());
        }
        if (request.getWarnThreshold() != null) {
            validateThreshold(request.getWarnThreshold());
            update.setWarnThreshold(request.getWarnThreshold());
        }
        if (request.getStatus() != null) {
            if (request.getStatus() != 0 && request.getStatus() != 1) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "预算状态只能为0或1");
            }
            update.setStatus(request.getStatus());
        }
        budgetMapper.updateById(update);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long id) {
        requireBudget(userId, id);
        budgetMapper.deleteById(id);
    }

    @Override
    public List<Map<String, Object>> progress(Long userId, String month) {
        String selectedMonth = parseMonth(month);
        YearMonth range = YearMonth.parse(selectedMonth);
        LocalDate start = range.atDay(1);
        LocalDate end = range.plusMonths(1).atDay(1);
        List<Bill> bills = billMapper.selectList(Wrappers.<Bill>lambdaQuery()
                .eq(Bill::getUserId, userId)
                .eq(Bill::getType, 2)
                .ge(Bill::getBillTime, start.atStartOfDay())
                .lt(Bill::getBillTime, end.atStartOfDay()));

        List<Map<String, Object>> result = new ArrayList<>();
        for (Budget budget : list(userId, selectedMonth)) {
            BigDecimal used = bills.stream()
                    .filter(bill -> budget.getCategoryId() == null || budget.getCategoryId().equals(bill.getCategoryId()))
                    .map(Bill::getAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal percent = used.multiply(HUNDRED).divide(budget.getAmount(), 2, RoundingMode.HALF_UP);
            boolean over = used.compareTo(budget.getAmount()) > 0;
            boolean warned = !over && percent.compareTo(budget.getWarnThreshold()) >= 0;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", budget.getId());
            item.put("budgetId", budget.getId());
            item.put("userId", budget.getUserId());
            item.put("categoryId", budget.getCategoryId());
            item.put("budgetType", budget.getBudgetType());
            item.put("amount", budget.getAmount());
            item.put("month", budget.getMonth());
            item.put("warnThreshold", budget.getWarnThreshold());
            item.put("status", budget.getStatus());
            item.put("used", used);
            item.put("progress", percent);
            item.put("isOverBudget", over);
            item.put("warned", warned);
            result.add(item);
        }
        return result;
    }

    private Budget requireBudget(Long userId, Long id) {
        Budget budget = budgetMapper.selectOne(Wrappers.<Budget>lambdaQuery()
                .eq(Budget::getId, id).eq(Budget::getUserId, userId));
        if (budget == null) throw new BusinessException(ResultCode.NOT_FOUND, "预算不存在");
        return budget;
    }

    private void validateCategory(Long userId, Long id) {
        if (id == null) throw new BusinessException(ResultCode.BAD_REQUEST, "分类预算必须选择支出分类");
        Category category = categoryMapper.selectOne(Wrappers.<Category>lambdaQuery()
                .eq(Category::getId, id).eq(Category::getType, 2).eq(Category::getStatus, 1)
                .and(query -> query.eq(Category::getUserId, userId).or().eq(Category::getUserId, SYSTEM_USER_ID)));
        if (category == null) throw new BusinessException(ResultCode.BAD_REQUEST, "所选分类不可用于支出预算");
    }

    private String parseMonth(String month) {
        String selected = StringUtils.hasText(month) ? month : YearMonth.now().toString();
        try {
            YearMonth.parse(selected);
            return selected;
        } catch (RuntimeException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "月份格式必须为yyyy-MM");
        }
    }

    private void validateAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.scale() > 2 || amount.compareTo(MAX_AMOUNT) > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "预算金额必须大于0、最多两位小数且不超过9999999999.99");
        }
    }

    private void validateThreshold(BigDecimal threshold) {
        if (threshold.scale() > 2 || threshold.compareTo(BigDecimal.ZERO) < 0 || threshold.compareTo(HUNDRED) > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "提醒阈值必须在0至100之间且最多两位小数");
        }
    }
}
