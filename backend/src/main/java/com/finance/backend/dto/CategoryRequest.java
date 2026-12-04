package com.finance.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class CategoryRequest {

    @NotBlank(message = "分类名称不能为空")
    @Size(max = 20, message = "分类名称不能超过20字符")
    private String name;

    @NotNull(message = "分类类型不能为空")
    private Integer type;

    @Size(max = 100, message = "图标长度不能超过100字符")
    private String icon;

    private Integer sortOrder;
}
