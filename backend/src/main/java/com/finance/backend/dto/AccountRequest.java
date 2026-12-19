package com.finance.backend.dto;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class AccountRequest {

    private String name;

    private Integer type;

    private BigDecimal initialBalance;

    private String currency;

    private String remark;
    private Boolean reactivate;
    private Integer status;
}
