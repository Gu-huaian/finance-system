package com.finance.backend.vo;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 年度统计报表 VO（供 ECharts）
 */
@Data
public class YearlyStatVO {

    /** 每月收支汇总（柱状图），全年12个月补齐 */
    private List<MonthlySummary> monthlyStats;

    /** 年度分类支出排行 TOP10（详细图） */
    private List<MonthlyStatVO.NameAmount> topCategories;

    @Data
    @NoArgsConstructor
    public static class MonthlySummary {
        private String month;
        private BigDecimal income;
        private BigDecimal expense;

        public MonthlySummary(String month, BigDecimal income, BigDecimal expense) {
            this.month = month;
            this.income = income;
            this.expense = expense;
        }
    }
}