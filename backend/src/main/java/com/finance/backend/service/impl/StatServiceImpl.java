package com.finance.backend.service.impl;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.finance.backend.common.BusinessException;
import com.finance.backend.common.ResultCode;
import com.finance.backend.entity.Bill;
import com.finance.backend.entity.Category;
import com.finance.backend.mapper.BillMapper;
import com.finance.backend.mapper.CategoryMapper;
import com.finance.backend.service.StatService;
import com.finance.backend.vo.MonthlyStatVO;
import com.finance.backend.vo.YearlyStatVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StatServiceImpl implements StatService {

    private static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final DateTimeFormatter DAY_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private static final int TYPE_INCOME = 1;
    private static final int TYPE_EXPENSE = 2;
    private static final int TOP_N = 10;

    private final BillMapper billMapper;
    private final CategoryMapper categoryMapper;

    @Override
    public MonthlyStatVO monthlyStat(Long userId, String month) {
        if (!StringUtils.hasText(month) || !month.matches("^\\d{4}-(0[1-9]|1[0-2])$")) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "月份格式必须为 yyyy-MM");
        }
        YearMonth ym = YearMonth.parse(month, MONTH_FORMATTER);
        LocalDate firstDay = ym.atDay(1);
        LocalDate lastDay = ym.atEndOfMonth();

        List<Bill> monthBills = billMapper.selectList(
                Wrappers.<Bill>lambdaQuery()
                        .eq(Bill::getUserId, userId)
                        .ge(Bill::getBillTime, firstDay.atStartOfDay())
                        .lt(Bill::getBillTime, lastDay.plusDays(1).atStartOfDay()));

        BigDecimal income = sumByType(monthBills, TYPE_INCOME);
        BigDecimal expense = sumByType(monthBills, TYPE_EXPENSE);

        MonthlyStatVO vo = new MonthlyStatVO();
        vo.setTotalIncome(income);
        vo.setTotalExpense(expense);
        vo.setBalance(income.subtract(expense));
        vo.setCategoryStats(categoryStats(monthBills));

        // 近30天每日收支趋势（以月底往前推29天，补齐缺失日期）
        LocalDate trendStart = lastDay.minusDays(29);
        Map<LocalDate, List<Bill>> byDay = monthBills.stream()
                .filter(b -> b.getBillTime() != null)
                .collect(Collectors.groupingBy(b -> b.getBillTime().toLocalDate()));
        List<MonthlyStatVO.DailyTrend> trend = new ArrayList<>();
        for (LocalDate d = trendStart; !d.isAfter(lastDay); d = d.plusDays(1)) {
            List<Bill> dayBills = byDay.getOrDefault(d, List.of());
            trend.add(new MonthlyStatVO.DailyTrend(
                    d.format(DAY_FORMATTER),
                    sumByType(dayBills, TYPE_INCOME),
                    sumByType(dayBills, TYPE_EXPENSE)));
        }
        vo.setDailyTrend(trend);
        return vo;
    }

    @Override
    public YearlyStatVO yearlyStat(Long userId, int year) {
        if (year < 1970 || year > Year.now().getValue() + 1) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "年份参数不合法");
        }
        LocalDate start = LocalDate.of(year, 1, 1);
        LocalDate end = LocalDate.of(year, 12, 31);

        List<Bill> yearBills = billMapper.selectList(
                Wrappers.<Bill>lambdaQuery()
                        .eq(Bill::getUserId, userId)
                        .ge(Bill::getBillTime, start.atStartOfDay())
                        .lt(Bill::getBillTime, end.plusDays(1).atStartOfDay()));

        Map<String, List<Bill>> byMonth = yearBills.stream()
                .filter(b -> b.getBillTime() != null)
                .collect(Collectors.groupingBy(b -> b.getBillTime().format(MONTH_FORMATTER)));

        YearlyStatVO vo = new YearlyStatVO();
        List<YearlyStatVO.MonthlySummary> monthlyStats = new ArrayList<>();
        for (int m = 1; m <= 12; m++) {
            String key = String.format("%04d-%02d", year, m);
            List<Bill> bills = byMonth.getOrDefault(key, List.of());
            monthlyStats.add(new YearlyStatVO.MonthlySummary(
                    key, sumByType(bills, TYPE_INCOME), sumByType(bills, TYPE_EXPENSE)));
        }
        vo.setMonthlyStats(monthlyStats);
        vo.setTopCategories(categoryStats(yearBills).stream().limit(TOP_N).collect(Collectors.toList()));
        return vo;
    }

    // ==================== 私有方法 ====================

    /** 汇总列表中某类型金额 */
    private BigDecimal sumByType(List<Bill> bills, int type) {
        return bills.stream()
                .filter(b -> b.getAmount() != null && b.getType() != null && b.getType() == type)
                .map(Bill::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** 支出按分类汇总（饼图数据，金额降序） */
    private List<MonthlyStatVO.NameAmount> categoryStats(List<Bill> bills) {
        List<Bill> expenseBills = bills.stream()
                .filter(b -> b.getType() != null && b.getType() == TYPE_EXPENSE)
                .collect(Collectors.toList());
        List<Long> categoryIds = expenseBills.stream()
                .map(Bill::getCategoryId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        Map<Long, String> nameMap = categoryIds.isEmpty() ? Map.of()
                : categoryMapper.selectBatchIds(categoryIds).stream()
                        .collect(Collectors.toMap(Category::getId, Category::getName));

        Map<String, BigDecimal> grouped = new java.util.HashMap<>();
        for (Bill b : expenseBills) {
            String name = nameMap.getOrDefault(b.getCategoryId(), "未分类");
            grouped.merge(name, b.getAmount() == null ? BigDecimal.ZERO : b.getAmount(), BigDecimal::add);
        }
        return grouped.entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .map(e -> new MonthlyStatVO.NameAmount(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }
}