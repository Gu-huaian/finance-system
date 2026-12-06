package com.finance.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class BillRequest {

    private Integer type;

    private Long accountId;

    private Long transferAccountId;

    private Long categoryId;

    @DecimalMin(value = "0.01", message = "金额必须大于0")
    private BigDecimal amount;

    @Size(max = 255, message = "备注不能超过255字符")
    private String remark;

    private String billTime;
}