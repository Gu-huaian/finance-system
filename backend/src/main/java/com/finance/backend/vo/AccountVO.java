package com.finance.backend.vo;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class AccountVO {

    private Long id;
    private String name;
    private Integer type;
    private BigDecimal initialBalance;
    private BigDecimal balance;
    private String currency;
    private String remark;
    private Integer status;
}