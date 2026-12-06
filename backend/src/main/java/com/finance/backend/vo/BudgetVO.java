package com.finance.backend.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 预算列表视图
 */
@Data
public class BudgetVO {

    private Long id;

    /** 预算生效月份 yyyy-MM */
    private String month;

    /** 关联分类ID，为空表示总预算 */
    private Long categoryId;

    private String categoryName;

    /** 预算类型：1-总预算，2-分类预算 */
    private Integer budgetType;

    private BigDecimal amount;

    /** 提醒阈值(百分比) */
    private BigDecimal threshold;
}