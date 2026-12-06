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
import com.finance.backend.vo.BudgetCurrentVO;
import com.finance.backend.vo.BudgetVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BudgetServiceImpl implements BudgetService {

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final BigDecimal DEFAULT_THRESHOLD = new BigDecimal("80.00");
    private static final String LEVEL_NORMAL = "NORMAL";
    private static final String LEVEL_WARN = "WARN";
    private static final String LEVEL_OVER = "OVER";

    private static final int TYPE_EXPENSE = 2;
    private static final Long SYSTEM_USER_ID = 0L;

    private final BudgetMapper budgetMapper;
    private final BillMapper billMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public Long setBudget(Long userId, BudgetRequest request) {
        String month = validMonth(request.getMonth());
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "预算金额必须大于0");
        }
        BigDecimal threshold = request.getThreshold() == null ? DEFAULT_THRESHOLD : request.getThreshold();
        if (threshold == null || threshold.signum() <= 0 || threshold.compareTo(new BigDecimal("100")) > 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "提醒阈值必须大于0且不超过100");
        }

        Long categoryId = request.getCategoryId();
        if (categoryId != null) {
            Category category = categoryMapper.selectById(categoryId);
            if (category == null || !category.getUserId().equals(userId) && !category.getUserId().equals(SYSTEM_USER_ID)) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "分类不存在");
            }
            if (category.getType() != 2) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "预算仅支持支出分类");
            }
        }

        Budget exist = budgetMapper.selectOne(
                Wrappers.<Budget>lambdaQuery()
                        .eq(Budget::getUserId, userId)
                        .eq(Budget::getMonth, month)
                        .eq(categoryId != null, Budget::getCategoryId, categoryId)
                        .isNull(categoryId == null, Budget::getCategoryId));
        if (exist != null) {
            Budget update = new Budget();
            update.setId(exist.getId());
            update.setAmount(request.getAmount());
            update.setWarnThreshold(threshold);
            budgetMapper.updateById(update);
            return exist.getId();
        }

        Budget budget = new Budget();
        budget.setUserId(userId);
        budget.setCategoryId(categoryId);
        budget.setBudgetType(categoryId == null ? 1 : 2);
        budget.setAmount(request.getAmount());
        budget.setMonth(month);
        budget.setWarnThreshold(threshold);
        budget.setStatus(1);
        budgetMapper.insert(budget);
        return budget.getId();
    }

    @Override
    public BudgetCurrentVO getCurrent(Long userId, String month) {
        String currentMonth = StringUtils.hasText(month) ? validMonth(month) : LocalDate.now().format(MONTH_FORMATTER);

        BudgetCurrentVO vo = new BudgetCurrentVO();
        vo.setMonth(currentMonth);

        BigDecimal usedAmount = sumExpense(userId, currentMonth, null);
        vo.setUsedAmount(usedAmount);

        Budget total = budgetMapper.selectOne(
                Wrappers.<Budget>lambdaQuery()
                        .eq(Budget::getUserId, userId)
                        .eq(Budget::getMonth, currentMonth)
                        .isNull(Budget::getCategoryId));
        if (total != null) {
            vo.setTotalBudget(total.getAmount());
            vo.setRemainingAmount(total.getAmount().subtract(usedAmount));
            vo.setTotalPercent(percent(usedAmount, total.getAmount()));
            vo.setAlertLevel(alertLevel(usedAmount, total.getAmount(), total.getWarnThreshold()));
        } else {
            vo.setTotalPercent(BigDecimal.ZERO);
            vo.setAlertLevel(LEVEL_NORMAL);
        }

        List<Budget> categoryBudgets = budgetMapper.selectList(
                Wrappers.<Budget>lambdaQuery()
                        .eq(Budget::getUserId, userId)
                        .eq(Budget::getMonth, currentMonth)
                        .isNotNull(Budget::getCategoryId)
                        .orderByAsc(Budget::getCategoryId));
        if (!categoryBudgets.isEmpty()) {
            List<Long> categoryIds = categoryBudgets.stream()
                    .map(Budget::getCategoryId)
                    .collect(Collectors.toList());
            Map<Long, String> nameMap = categoryMapper.selectBatchIds(categoryIds).stream()
                    .collect(Collectors.toMap(Category::getId, Category::getName));
            List<BudgetCurrentVO.CategoryBudget> categories = new ArrayList<>();
            for (Budget b : categoryBudgets) {
                BigDecimal used = sumExpense(userId, currentMonth, b.getCategoryId());
                BudgetCurrentVO.CategoryBudget item = new BudgetCurrentVO.CategoryBudget();
                item.setCategoryId(b.getCategoryId());
                item.setCategoryName(nameMap.get(b.getCategoryId()));
                item.setBudget(b.getAmount());
                item.setUsed(used);
                item.setRemaining(b.getAmount().subtract(used));
                item.setPercent(percent(used, b.getAmount()));
                item.setAlertLevel(alertLevel(used, b.getAmount(), b.getWarnThreshold()));
                categories.add(item);
            }
            vo.setCategories(categories);
        }
        return vo;
    }

    @Override
    public List<BudgetVO> listBudgets(Long userId, String month) {
        String target = month == null || month.isBlank() ? null : validMonth(month);
        List<Budget> budgets = budgetMapper.selectList(
                Wrappers.<Budget>lambdaQuery()
                        .eq(Budget::getUserId, userId)
                        .eq(target != null, Budget::getMonth, target)
                        .orderByDesc(Budget::getMonth)
                        .orderByAsc(Budget::getCategoryId));
        Map<Long, String> nameMap = new LinkedHashMap<>();
        List<Long> categoryIds = budgets.stream()
                .map(Budget::getCategoryId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        if (!categoryIds.isEmpty()) {
            nameMap = categoryMapper.selectBatchIds(categoryIds).stream()
                    .collect(Collectors.toMap(Category::getId, Category::getName));
        }
        Map<Long, String> names = nameMap;
        return budgets.stream().map(b -> {
            BudgetVO vo = new BudgetVO();
            vo.setId(b.getId());
            vo.setMonth(b.getMonth());
            vo.setCategoryId(b.getCategoryId());
            vo.setCategoryName(b.getCategoryId() == null ? null : names.get(b.getCategoryId()));
            vo.setBudgetType(b.getBudgetType());
            vo.setAmount(b.getAmount());
            vo.setThreshold(b.getWarnThreshold());
            return vo;
        }).collect(Collectors.toList());
    }

    // ==================== 私有方法 ====================

    /** 校验月份格式 yyyy-MM */
    private String validMonth(String month) {
        if (!StringUtils.hasText(month)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "月份不能为空");
        }
        try {
            LocalDate.parse(month + "-01");
        } catch (DateTimeParseException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "月份格式必须为 yyyy-MM");
        }
        return month;
    }

    /** 统计某月支出：categoryId 为空时统计该月全部支出 */
    private BigDecimal sumExpense(Long userId, String month, Long categoryId) {
        LocalDate monthDate = LocalDate.parse(month + "-01");
        LocalDateTime start = monthDate.atStartOfDay();
        LocalDateTime end = monthDate.plusMonths(1).atStartOfDay();

        List<Bill> bills = billMapper.selectList(
                Wrappers.<Bill>lambdaQuery()
                        .eq(Bill::getUserId, userId)
                        .eq(Bill::getType, TYPE_EXPENSE)
                        .ge(Bill::getBillTime, start)
                        .lt(Bill::getBillTime, end)
                        .eq(categoryId != null, Bill::getCategoryId, categoryId));
        return bills.stream()
                .map(Bill::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
    }

    /** 使用比例 percent = used / amount * 100 */
    private BigDecimal percent(BigDecimal used, BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || used == null || used.signum() < 0) {
            return BigDecimal.ZERO;
        }
        return used.multiply(new BigDecimal("100"))
                .divide(amount, 1, RoundingMode.HALF_UP);
    }

    /** 提醒级别：OVER-超支 WARN-达阈值 NORMAL-正常 */
    private String alertLevel(BigDecimal used, BigDecimal amount, BigDecimal threshold) {
        BigDecimal safeThreshold = threshold == null ? DEFAULT_THRESHOLD : threshold;
        if (used.compareTo(amount) >= 0) {
            return LEVEL_OVER;
        }
        if (percent(used, amount).compareTo(safeThreshold) >= 0) {
            return LEVEL_WARN;
        }
        return LEVEL_NORMAL;
    }
}