package com.finance.backend.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class BillVO {

    private Long id;
    private Long userId;
    private Long accountId;
    private String accountName;
    private Long transferAccountId;
    private String transferAccountName;
    private Long categoryId;
    private String categoryName;
    private Integer type;
    private BigDecimal amount;
    private LocalDateTime billTime;
    private String remark;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}