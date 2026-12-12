package com.finance.backend.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CategoryRequest {

    @Size(max = 20, message = "分类名称不能超过20字符")
    private String name;

    private Integer type;

    @Size(max = 100, message = "图标长度不能超过100字符")
    private String icon;

    private Integer sortOrder;
}
