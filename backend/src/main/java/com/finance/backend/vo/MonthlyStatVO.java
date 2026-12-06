package com.finance.backend.vo;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 月度统计报表 VO（供 ECharts）
 */
@Data
public class MonthlyStatVO {

    /** 当月总收入 */
    private BigDecimal totalIncome;

    /** 当月总支出 */
    private BigDecimal totalExpense;

    /** 当月结余 (= 收入 - 支出) */
    private BigDecimal balance;

    /** 支出按分类汇总（饼图） */
    private List<NameAmount> categoryStats;

    /** 近30天每日收支趋势（折线图） */
    private List<DailyTrend> dailyTrend;

    @Data
    @NoArgsConstructor
    public static class NameAmount {
        private String name;
        private BigDecimal amount;

        public NameAmount(String name, BigDecimal amount) {
            this.name = name;
            this.amount = amount;
        }
    }

    @Data
    @NoArgsConstructor
    public static class DailyTrend {
        private String date;
        private BigDecimal income;
        private BigDecimal expense;

        public DailyTrend(String date, BigDecimal income, BigDecimal expense) {
            this.date = date;
            this.income = income;
            this.expense = expense;
        }
    }
}