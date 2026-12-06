package com.finance.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class BudgetRequest {

    /** 预算生效月份 yyyy-MM */
    private String month;

    /** 关联分类ID，为空表示总预算 */
    private Long categoryId;

    @DecimalMin(value = "0.01", message = "预算金额必须大于0")
    private BigDecimal amount;

    /** 提醒阈值(百分比)，不传默认80 */
    private BigDecimal threshold;
}