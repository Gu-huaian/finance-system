package com.finance.backend.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class BillRequest {

    private Integer type;

    private Long accountId;

    private Long transferAccountId;

    private Long categoryId;

    private BigDecimal amount;

    private String billTime;

    private String remark;
}
