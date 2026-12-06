package com.finance.backend.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 当月预算进度视图：总预算 + 已花费 + 剩余 + 分类预算明细
 */
@Data
public class BudgetCurrentVO {

    /** 预算月份 yyyy-MM */
    private String month;

    /** 当月已花费（总支出） */
    private BigDecimal usedAmount;

    /** 当月总预算金额（未设置时为 null） */
    private BigDecimal totalBudget;

    /** 剩余金额（总预算-已花费，总预算未设置时为 null） */
    private BigDecimal remainingAmount;

    /** 总预算使用比例（百分数） */
    private BigDecimal totalPercent;

    /** 总预算提醒级别：NORMAL-正常 WARN-达阈值 OVER-超支 */
    private String alertLevel;

    /** 各分类预算使用情况 */
    private List<CategoryBudget> categories;

    @Data
    public static class CategoryBudget {

        private Long categoryId;

        private String categoryName;

        private BigDecimal budget;

        private BigDecimal used;

        private BigDecimal remaining;

        private BigDecimal percent;

        private String alertLevel;
    }
}