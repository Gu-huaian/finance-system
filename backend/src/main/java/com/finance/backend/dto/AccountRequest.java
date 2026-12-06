package com.finance.backend.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AccountRequest {

    @Size(max = 20, message = "账户名称不能超过20字符")
    private String name;

    private Integer type;

    private BigDecimal initialBalance;

    private String currency;

    @Size(max = 255, message = "备注不能超过255字符")
    private String remark;
}