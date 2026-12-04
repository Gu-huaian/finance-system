package com.finance.backend.vo;

import lombok.Data;

@Data
public class CategoryVO {

    private Long id;
    private Long userId;
    private String name;
    private Integer type;
    private String icon;
    private Integer sortOrder;
}
