package com.finance.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AiParseRequest {

    @NotBlank(message = "请输入记账描述")
    @Size(max = 300, message = "记账描述不能超过300字符")
    private String text;
}
