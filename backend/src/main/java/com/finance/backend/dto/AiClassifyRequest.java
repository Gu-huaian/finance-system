package com.finance.backend.dto;

import lombok.Data;

@Data
public class AiClassifyRequest {

    /** 账单描述文本 */
    private String text;

    /** 用户ID（可选，取当前登录用户） */
    private Long userId;
}