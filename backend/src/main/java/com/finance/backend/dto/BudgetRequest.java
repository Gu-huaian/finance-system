package com.finance.backend.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class BudgetRequest {

    private Integer budgetType;

    private Long categoryId;

    private BigDecimal amount;

    private String month;

    private BigDecimal warnThreshold;

    private Integer status;
}
