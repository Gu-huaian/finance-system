package com.finance.backend.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.finance.backend.common.BusinessException;
import com.finance.backend.common.ResultCode;
import com.finance.backend.entity.Bill;
import com.finance.backend.entity.Category;
import com.finance.backend.mapper.BillMapper;
import com.finance.backend.mapper.CategoryMapper;
import com.finance.backend.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatisticsServiceImpl implements StatisticsService {

    private static final long SYSTEM_USER_ID = 0L;
    private final BillMapper billMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public Map<String, Object> summary(Long userId, String month) {
        YearMonth selected = parseMonth(month);
        List<Bill> bills = billsForMonth(userId, selected);
        BigDecimal income = total(bills, 1, null);
        BigDecimal expense = total(bills, 2, null);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("month", selected.toString());
        result.put("income", income);
        result.put("expense", expense);
        result.put("balance", income.subtract(expense));
        return result;
    }

    @Override
    public Map<String, Object> trend(Long userId, int months) {
        if (months < 1 || months > 12) throw new BusinessException(ResultCode.BAD_REQUEST, "趋势月份数必须在1至12之间");
        YearMonth current = YearMonth.now();
        List<String> monthNames = new ArrayList<>();
        List<BigDecimal> incomes = new ArrayList<>();
        List<BigDecimal> expenses = new ArrayList<>();
        for (int offset = months - 1; offset >= 0; offset--) {
            YearMonth selected = current.minusMonths(offset);
            List<Bill> bills = billsForMonth(userId, selected);
            monthNames.add(selected.toString());
            incomes.add(total(bills, 1, null));
            expenses.add(total(bills, 2, null));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("months", monthNames);
        result.put("income", incomes);
        result.put("expense", expenses);
        return result;
    }

    @Override
    public List<Map<String, Object>> categories(Long userId, String month, int type) {
        if (type != 1 && type != 2) throw new BusinessException(ResultCode.BAD_REQUEST, "统计类型只能为1(收入)或2(支出)");
        List<Bill> bills = billsForMonth(userId, parseMonth(month)).stream()
                .filter(bill -> bill.getType() == type).toList();
        BigDecimal total = bills.stream().map(Bill::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<Long, BigDecimal> amounts = bills.stream().collect(Collectors.groupingBy(Bill::getCategoryId,
                Collectors.reducing(BigDecimal.ZERO, Bill::getAmount, BigDecimal::add)));
        List<Category> categories = categoryMapper.selectList(Wrappers.<Category>lambdaQuery()
                .and(query -> query.eq(Category::getUserId, userId).or().eq(Category::getUserId, SYSTEM_USER_ID))
                .eq(Category::getType, type));
        return categories.stream()
                .map(category -> {
                    BigDecimal amount = amounts.getOrDefault(category.getId(), BigDecimal.ZERO);
                    if (amount.signum() == 0) return null;
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("categoryId", category.getId());
                    row.put("categoryName", category.getName());
                    row.put("amount", amount);
                    row.put("percent", total.signum() == 0 ? BigDecimal.ZERO
                            : amount.divide(total, 6, RoundingMode.HALF_UP));
                    return row;
                })
                .filter(row -> row != null)
                .sorted(Comparator.comparing((Map<String, Object> row) -> (BigDecimal) row.get("amount")).reversed())
                .toList();
    }

    private List<Bill> billsForMonth(Long userId, YearMonth month) {
        LocalDate start = month.atDay(1);
        LocalDate end = month.plusMonths(1).atDay(1);
        return billMapper.selectList(Wrappers.<Bill>lambdaQuery()
                .eq(Bill::getUserId, userId)
                .in(Bill::getType, 1, 2)
                .ge(Bill::getBillTime, start.atStartOfDay())
                .lt(Bill::getBillTime, end.atStartOfDay()));
    }

    private BigDecimal total(List<Bill> bills, int type, Long categoryId) {
        return bills.stream().filter(bill -> bill.getType() == type)
                .filter(bill -> categoryId == null || categoryId.equals(bill.getCategoryId()))
                .map(Bill::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private YearMonth parseMonth(String month) {
        try {
            return YearMonth.parse(StringUtils.hasText(month) ? month : YearMonth.now().toString());
        } catch (RuntimeException e) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "月份格式必须为yyyy-MM");
        }
    }
}
